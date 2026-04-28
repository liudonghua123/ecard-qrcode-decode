/* Copyright 2021 Supwisdom Inc. All right reserved. */

#include <stdarg.h>
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>
#include <stdlib.h>
#include "unicore_def.h"


/**
 * 处理失败
 */
#define RET_FAILED -1

/**
 * 输入数据错误
 */
#define RET_INPUT_ERR -4

/**
 * 未找到数据元
 */
#define RET_NOT_FOUND -3

/**
 * 无权限获取数据元
 */
#define RET_NO_RIGHT -2

/**
 * 成功
 */
#define RET_OK 0

#ifdef __cplusplus
extern "C" {
#endif // __cplusplus

/**
 * 用密码串创建上下文资源
 * properties - 密码串
 * len - 密码串长度
 * client_id - 客户端应用ID
 * client_id_len - 客户端应用ID长度
 */
Context *create_context_use_properties(const uint8_t *properties,
                                       uint32_t len,
                                       const uint8_t *client_id,
                                       uint32_t client_id_len);

/**
 * QrCode解码, 返回QrCode资源对象
 */
QrData *decode_qrcode(const Context *ctx,
                      const uint8_t *qrdata,
                      size_t qr_len,
                      unsigned long long sys_time,
                      int offset);

/**
 * 释放Context上下文资源
 */
void free_context(Context *ctx);

/**
 * 获取QrCode数据元版本
 */
int get_qrdata_ver(const QrData *qrdata);

/**
 * 获取QrCode中的指定数据源
 */
int qrdata_get_data(const Context *ctx, const QrData *qrdata, int id, uint8_t *output);

#ifdef __cplusplus
} // extern "C"
#endif // __cplusplus
