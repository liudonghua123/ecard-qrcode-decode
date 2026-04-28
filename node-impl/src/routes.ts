import type { FastifyRequest, FastifyReply } from 'fastify';
import axios from 'axios';
import { loadNativeLibrary, getNativeBindings, type Pointer } from './native.js';

interface AuthTokenRequest {
  gatewayBaseUrl: string;
  clientId: string;
  clientSecret: string;
  scope?: string;
}

interface AuthTokenResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

interface SystemKeyRequest {
  gatewayBaseUrl: string;
  clientId: string;
  clientSecret: string;
  scope?: string;
  appId?: string;
}

interface SystemKeyResponse {
  key: string;
  offset: number;
}

interface DecodeRequest {
  qrData: string;
  properties: string;
  clientId: string;
  timeOffset?: number;
}

interface DecodeResponse {
  data: Record<number, string>;
  timestamp: number;
}

interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data?: T;
}

// Token cache
let cachedToken: string | null = null;
let tokenExpireTime = 0;
let lastGatewayBaseUrl: string | null = null;

export async function getToken(
  request: FastifyRequest<{ Body: AuthTokenRequest }>,
  reply: FastifyReply
): Promise<void> {
  const { gatewayBaseUrl, clientId, clientSecret } = request.body;

  if (!gatewayBaseUrl || !clientId || !clientSecret) {
    reply.code(400).send({
      success: false,
      message: 'Missing required parameters: gatewayBaseUrl, clientId, clientSecret'
    } as ApiResponse<never>);
    return;
  }

  try {
    if (cachedToken && Date.now() < tokenExpireTime && gatewayBaseUrl === lastGatewayBaseUrl) {
      reply.send({
        success: true,
        data: {
          accessToken: cachedToken,
          expiresIn: Math.floor((tokenExpireTime - Date.now()) / 1000)
        } as AuthTokenResponse
      } as ApiResponse<AuthTokenResponse>);
      return;
    }

    const response = await axios.post(
      `${gatewayBaseUrl}/v1/auth/sign`,
      {
        clientID: clientId,
        secret: clientSecret
      },
      {
        headers: { 'Content-Type': 'application/json' },
        timeout: 30000
      }
    );

    const data = response.data as Record<string, unknown>;
    if (data.token) {
      cachedToken = data.token as string;
      lastGatewayBaseUrl = gatewayBaseUrl;
      tokenExpireTime = Date.now() + ((data.expireAt as number) - 300) * 1000;

      reply.send({
        success: true,
        data: {
          accessToken: data.token,
          tokenType: 'Bearer',
          expiresIn: data.expireAt
        } as AuthTokenResponse
      } as ApiResponse<AuthTokenResponse>);
      return;
    }

    reply.code(400).send({
      success: false,
      message: (data.message as string) || 'Failed to get access token'
    } as ApiResponse<never>);
  } catch (error) {
    const err = error as { response?: { data?: Record<string, unknown> }; message: string };
    const message = err.response?.data?.message as string || err.message;
    reply.code(500).send({
      success: false,
      message: `Failed to get access token: ${message}`
    } as ApiResponse<never>);
  }
}

export async function getSystemKey(
  request: FastifyRequest<{ Body: SystemKeyRequest }>,
  reply: FastifyReply
): Promise<void> {
  const { gatewayBaseUrl, clientId, clientSecret, appId } = request.body;

  if (!gatewayBaseUrl || !clientId || !clientSecret) {
    reply.code(400).send({
      success: false,
      message: 'Missing required parameters: gatewayBaseUrl, clientId, clientSecret'
    } as ApiResponse<never>);
    return;
  }

  try {
    let token = cachedToken;
    if (!token || gatewayBaseUrl !== lastGatewayBaseUrl || Date.now() >= tokenExpireTime) {
      const tokenResponse = await axios.post(
        `${gatewayBaseUrl}/v1/auth/sign`,
        {
          clientID: clientId,
          secret: clientSecret
        },
        {
          headers: { 'Content-Type': 'application/json' },
          timeout: 30000
        }
      );

      const tokenData = tokenResponse.data as Record<string, unknown>;
      if (!tokenData.token) {
        reply.code(400).send({
          success: false,
          message: (tokenData.message as string) || 'Failed to get access token'
        } as ApiResponse<never>);
        return;
      }

      token = tokenData.token as string;
      cachedToken = token;
      lastGatewayBaseUrl = gatewayBaseUrl;
      tokenExpireTime = Date.now() + ((tokenData.expireAt as number) - 300) * 1000;
    }

    const timestamp = new Date().toISOString().replace(/[-:]/g, '').replace(/\.\d{3}/, '');
    const headers: Record<string, string> = {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    };

    if (appId) {
      headers['X-APPID'] = `encode#${appId}`;
    }

    const response = await axios.post(
      `${gatewayBaseUrl}/onecode/decode/v1/systemkey`,
      { timestamp },
      { headers, timeout: 30000 }
    );

    const data = response.data as Record<string, unknown>;
    if (data.key) {
      reply.send({
        success: true,
        data: {
          key: data.key as string,
          offset: (data.offset as number) || 0
        } as SystemKeyResponse
      } as ApiResponse<SystemKeyResponse>);
      return;
    }

    reply.code(400).send({
      success: false,
      message: (data.message as string) || 'Failed to get system key',
      data: {
        code: data.code as string,
        message: data.message as string
      }
    } as ApiResponse<Record<string, string>>);
  } catch (error) {
    const err = error as { response?: { data?: Record<string, unknown> }; message: string };
    const message = err.response?.data?.message as string || err.message;
    reply.code(500).send({
      success: false,
      message: `Failed to get system key: ${message}`
    } as ApiResponse<never>);
  }
}

export async function decodeQrCode(
  request: FastifyRequest<{ Body: DecodeRequest }>,
  reply: FastifyReply
): Promise<void> {
  const { qrData, properties, clientId, timeOffset = 0 } = request.body;

  if (!qrData || !properties || !clientId) {
    reply.code(400).send({
      success: false,
      message: 'Missing required parameters: qrData, properties, clientId'
    } as ApiResponse<never>);
    return;
  }

  try {
    await loadNativeLibrary();
    const native = getNativeBindings();

    const propBytes = Buffer.from(properties, 'utf8');
    const clientIdBytes = Buffer.from(clientId, 'utf8');
    const qrBytes = Buffer.from(qrData, 'utf8');

    const ctx = native.create_context_use_properties(propBytes, clientIdBytes);
    if (!ctx || ctx.isNull()) {
      reply.code(500).send({
        success: false,
        message: 'Failed to create context'
      } as ApiResponse<never>);
      return;
    }

    let qr: Pointer | null = null;
    const result: Record<number, string> = {};

    try {
      const sysTime = Math.floor(Date.now() / 1000);
      qr = native.decode_qrcode(ctx._ptr, qrBytes, sysTime, parseInt(String(timeOffset), 10));

      if (!qr || qr.isNull()) {
        reply.code(500).send({
          success: false,
          message: 'Failed to decode QR code'
        } as ApiResponse<never>);
        return;
      }

      for (const id of [1, 2, 3, 4, 5, 6, 7, 8]) {
        const outputBuf = Buffer.alloc(64);
        const len = native.qrdata_get_data(ctx._ptr, qr._ptr, id, outputBuf);

        if (len > 0) {
          result[id] = outputBuf.toString('utf8', 0, len);
        }
      }
    } finally {
      if (qr && !qr.isNull()) {
        native.free_qrdata(qr._ptr);
      }
      if (ctx && !ctx.isNull()) {
        native.free_context(ctx._ptr);
      }
    }

    reply.send({
      success: true,
      data: {
        data: result,
        timestamp: Math.floor(Date.now() / 1000)
      } as DecodeResponse
    } as ApiResponse<DecodeResponse>);
  } catch (error) {
    console.error('Decode error:', error);
    reply.code(500).send({
      success: false,
      message: `Failed to decode QR code: ${(error as Error).message}`
    } as ApiResponse<never>);
  }
}

export async function clearCache(
  _request: FastifyRequest,
  reply: FastifyReply
): Promise<void> {
  cachedToken = null;
  tokenExpireTime = 0;
  lastGatewayBaseUrl = null;

  reply.send({
    success: true,
    message: 'Token cache cleared'
  } as ApiResponse<string>);
}