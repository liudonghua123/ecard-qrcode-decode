import 'dotenv/config';
import Fastify from 'fastify';
import fastifyStatic from '@fastify/static';
import Handlebars from 'handlebars';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { loadNativeLibrary } from './native.js';
import * as routes from './routes.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

// Get project root - go up from src or dist folder
const projectRoot = path.resolve(__dirname, '..');

// Determine if running from dist or src
const isDist = path.basename(__dirname) === 'dist';
const viewsPath = isDist ? path.join(__dirname, 'views') : path.join(projectRoot, 'src', 'views');

interface EnvConfig {
  PORT: string;
  HOST: string;
  GATEWAY_BASE_URL: string;
  CLIENT_ID: string;
  CLIENT_SECRET: string;
  SCOPE: string;
  APP_ID: string;
  TIME_OFFSET: string;
  NATIVE_LIB_PATH: string;
}

const config: EnvConfig = {
  PORT: process.env.PORT || '8080',
  HOST: process.env.HOST || '0.0.0.0',
  GATEWAY_BASE_URL: process.env.GATEWAY_BASE_URL || 'http://121.48.161.185:11111',
  CLIENT_ID: process.env.CLIENT_ID || '',
  CLIENT_SECRET: process.env.CLIENT_SECRET || '',
  SCOPE: process.env.SCOPE || 'door:v1:scan',
  APP_ID: process.env.APP_ID || '',
  TIME_OFFSET: process.env.TIME_OFFSET || '0',
  NATIVE_LIB_PATH: process.env.NATIVE_LIB_PATH || ''
};

const fastify = Fastify({
  logger: true
});

// Register static file serving
await fastify.register(fastifyStatic, {
  root: viewsPath,
  prefix: '/static/'
});

// Load and compile HTML template
const templatePath = path.join(viewsPath, 'index.html');
let indexTemplate: HandlebarsTemplateDelegate | null = null;

try {
  if (fs.existsSync(templatePath)) {
    const templateContent = fs.readFileSync(templatePath, 'utf8');
    const processedContent = templateContent
      .replace(/\{\{gatewayBaseUrl\}\}/g, config.GATEWAY_BASE_URL)
      .replace(/\{\{clientId\}\}/g, config.CLIENT_ID)
      .replace(/\{\{clientSecret\}\}/g, config.CLIENT_SECRET)
      .replace(/\{\{scope\}\}/g, config.SCOPE)
      .replace(/\{\{appId\}\}/g, config.APP_ID)
      .replace(/\{\{timeOffset\}\}/g, config.TIME_OFFSET);
    indexTemplate = Handlebars.compile(processedContent);
    console.log(`Template loaded from: ${templatePath}`);
  } else {
    console.error(`Template not found: ${templatePath}`);
  }
} catch (error) {
  console.error('Failed to load template:', (error as Error).message);
}

fastify.get('/', async (_request, reply) => {
  if (indexTemplate) {
    const html = indexTemplate({
      gatewayBaseUrl: config.GATEWAY_BASE_URL,
      clientId: config.CLIENT_ID,
      clientSecret: config.CLIENT_SECRET,
      scope: config.SCOPE,
      appId: config.APP_ID,
      timeOffset: config.TIME_OFFSET
    });
    reply.header('Content-Type', 'text/html; charset=utf-8');
    return html;
  }
  return reply.code(500).send('<html><body><h1>Template not found</h1><p>Please ensure views/index.html exists</p></body></html>');
});

fastify.post('/api/get-token', routes.getToken);
fastify.post('/api/get-system-key', routes.getSystemKey);
fastify.post('/api/decode', routes.decodeQrCode);
fastify.post('/api/clear-cache', routes.clearCache);

fastify.get('/health', async () => {
  return { status: 'ok', timestamp: new Date().toISOString() };
});

async function initialize(): Promise<void> {
  try {
    await loadNativeLibrary();
    console.log('Native library initialized successfully');
  } catch (error) {
    console.warn('Warning: Failed to load native library:', (error as Error).message);
    console.warn('QR code decoding may not be available');
  }
}

const start = async (): Promise<void> => {
  try {
    await initialize();

    const port = parseInt(config.PORT, 10);
    const host = config.HOST;

    await fastify.listen({ port, host });
    console.log(`Server running at http://${host}:${port}`);
  } catch (error) {
    fastify.log.error(error);
    process.exit(1);
  }
};

start();