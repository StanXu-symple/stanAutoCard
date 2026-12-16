/**
 * 浏览器本地离线 2FA（RFC 6238 TOTP / HMAC-SHA1）计算与密钥解析工具模块。
 * 采用纯 TypeScript 实现 SHA-1 与 HMAC-SHA1，不依赖 Web Crypto Secure Context，
 * 确保在 HTTPS、localhost 及纯 HTTP IP 访问场景下均可 100% 本地离线稳定算码。
 */

const BASE32_ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567'
const BASE32_LOOKUP: Record<string, number> = Object.fromEntries(
  BASE32_ALPHABET.split('').map((ch, idx) => [ch, idx])
)

/**
 * TOTP 默认参数常量。
 */
export const TOTP_DEFAULTS = {
  PERIOD_SECONDS: 30,
  DIGITS: 6,
  EXPIRING_THRESHOLD_SECONDS: 5
} as const

/**
 * 密钥解析结果类型定义。
 */
export interface ParsedSecretResult {
  status: 'empty' | 'valid' | 'invalid'
  secretBytes?: Uint8Array
  normalizedSecret?: string
  period: number
  digits: number
  extractedSource?: 'triplet' | 'otpauth'
  errorMessage?: string
}

/**
 * 实时 TOTP 计算快照。
 */
export interface TotpSnapshot {
  currentCode: string
  nextCode: string
  remainingSeconds: number
  progressPercent: number
  isExpiring: boolean
}

/**
 * 解析用户粘贴的 2FA 密钥输入。
 * 支持三种常见格式：
 * 1. 纯 Base32 密钥（允许大小写、空格、短横线、换行与末尾 `=` 填充）
 * 2. 整串账号格式（如 `账号-----密码-----2FA密钥` 或 `---` 分隔，自动提取第三段）
 * 3. 标准 `otpauth://totp/...` URI（自动提取 `secret`、`period` 与 `digits` 参数）
 */
export function parseTotpInput(rawInput: string): ParsedSecretResult {
  const trimmed = rawInput.trim()
  if (!trimmed) {
    return {
      status: 'empty',
      period: TOTP_DEFAULTS.PERIOD_SECONDS,
      digits: TOTP_DEFAULTS.DIGITS
    }
  }

  let candidate = trimmed
  let extractedSource: 'triplet' | 'otpauth' | undefined
  let period: number = TOTP_DEFAULTS.PERIOD_SECONDS
  let digits: number = TOTP_DEFAULTS.DIGITS

  // 1. 识别标准 otpauth:// URI
  if (/^otpauth:\/\//i.test(trimmed)) {
    try {
      const parsedUrl = new URL(trimmed)
      const secretParam = parsedUrl.searchParams.get('secret')
      if (secretParam) {
        candidate = secretParam.trim()
        extractedSource = 'otpauth'
      }
      const periodParam = Number(parsedUrl.searchParams.get('period'))
      if (Number.isInteger(periodParam) && periodParam >= 5 && periodParam <= 300) {
        period = periodParam
      }
      const digitsParam = Number(parsedUrl.searchParams.get('digits'))
      if (digitsParam === 6 || digitsParam === 8) {
        digits = digitsParam
      }
    } catch {
      // 非标准 URL 时回落到常规字符校验并提示用户
    }
  } else {
    // 2. 识别三段及以上 `---` / `-----` 拼接串（账号-----密码-----2FA密钥）
    const parts = trimmed.split(/-{3,}/)
    if (parts.length >= 3 && parts[2].trim()) {
      candidate = parts[2].trim()
      extractedSource = 'triplet'
    }
  }

  // 去除空白与连字符，统一转为大写并去除末尾 Base32 填充符 `=`
  const cleaned = candidate.replace(/[\s-]+/g, '').toUpperCase().replace(/=+$/g, '')
  if (!cleaned) {
    return {
      status: 'invalid',
      period,
      digits,
      errorMessage: '密钥为空或只包含无效符号。2FA 密钥只由字母 A–Z 和数字 2–7 组成，请重新粘贴。'
    }
  }

  // 收集所有非法字符并去重提示，帮助用户快速定位误粘内容
  const invalidChars: string[] = []
  for (const ch of cleaned) {
    if (BASE32_LOOKUP[ch] === undefined && !invalidChars.includes(ch)) {
      invalidChars.push(ch)
    }
  }
  if (invalidChars.length > 0) {
    const displayBadChars = invalidChars.slice(0, 6).join(' ')
    return {
      status: 'invalid',
      period,
      digits,
      errorMessage: `密钥里有认不出的字符「${displayBadChars}」。2FA 密钥只由字母 A–Z 和数字 2–7 组成，检查一下是不是粘错了，或者把密码也粘进来了。`
    }
  }

  const secretBytes = decodeBase32(cleaned)
  if (secretBytes.length === 0) {
    return {
      status: 'invalid',
      period,
      digits,
      errorMessage: '密钥长度过短，无法解码出有效字节，请检查是否粘贴完整。'
    }
  }

  return {
    status: 'valid',
    secretBytes,
    normalizedSecret: cleaned,
    period,
    digits,
    extractedSource
  }
}

/**
 * 将合法的大写 Base32 字符串解码为字节数组（RFC 4648）。
 */
export function decodeBase32(normalizedBase32: string): Uint8Array {
  let bits = 0
  let value = 0
  const bytes: number[] = []

  for (let i = 0; i < normalizedBase32.length; i++) {
    const idx = BASE32_LOOKUP[normalizedBase32[i]]
    if (idx === undefined) {
      continue
    }
    value = (value << 5) | idx
    bits += 5
    if (bits >= 8) {
      bits -= 8
      bytes.push((value >>> bits) & 0xff)
    }
  }

  return new Uint8Array(bytes)
}

/**
 * 计算指定时间步计数器对应的 HOTP/TOTP 验证码（RFC 4226 / RFC 6238）。
 */
export function generateHotpCode(secretBytes: Uint8Array, counter: number, digits = 6): string {
  const counterBuffer = new Uint8Array(8)
  const high = Math.floor(counter / 0x100000000)
  const low = counter >>> 0

  counterBuffer[0] = (high >>> 24) & 0xff
  counterBuffer[1] = (high >>> 16) & 0xff
  counterBuffer[2] = (high >>> 8) & 0xff
  counterBuffer[3] = high & 0xff
  counterBuffer[4] = (low >>> 24) & 0xff
  counterBuffer[5] = (low >>> 16) & 0xff
  counterBuffer[6] = (low >>> 8) & 0xff
  counterBuffer[7] = low & 0xff

  const digest = hmacSha1(secretBytes, counterBuffer)
  const offset = digest[digest.length - 1] & 0x0f
  const binary =
    ((digest[offset] & 0x7f) << 24) |
    ((digest[offset + 1] & 0xff) << 16) |
    ((digest[offset + 2] & 0xff) << 8) |
    (digest[offset + 3] & 0xff)

  const modulo = Math.pow(10, digits)
  return String((binary >>> 0) % modulo).padStart(digits, '0')
}

/**
 * 根据当前毫秒时间戳生成当前验证码、下一个验证码及倒计时进度快照。
 */
export function computeTotpSnapshot(
  secretBytes: Uint8Array,
  nowMs: number = Date.now(),
  periodSeconds: number = TOTP_DEFAULTS.PERIOD_SECONDS,
  digits: number = TOTP_DEFAULTS.DIGITS
): TotpSnapshot {
  const periodMs = periodSeconds * 1000
  const counter = Math.floor(nowMs / periodMs)
  const elapsedMs = ((nowMs % periodMs) + periodMs) % periodMs
  const remainMs = periodMs - elapsedMs
  const remainingSeconds = Math.max(1, Math.ceil(remainMs / 1000))
  const progressPercent = Math.max(0, Math.min(100, (remainMs / periodMs) * 100))

  return {
    currentCode: generateHotpCode(secretBytes, counter, digits),
    nextCode: generateHotpCode(secretBytes, counter + 1, digits),
    remainingSeconds,
    progressPercent,
    isExpiring: remainingSeconds <= TOTP_DEFAULTS.EXPIRING_THRESHOLD_SECONDS
  }
}

/**
 * 格式化本地时间为 HH:mm:ss 字符串。
 */
export function formatLocalClock(date: Date = new Date()): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

/**
 * 兼容性文本复制工具：优先使用现代 Clipboard API，在纯 HTTP 环境下自动降级到 textarea 选中复制。
 */
export async function copyToClipboard(text: string): Promise<boolean> {
  if (!text) return false

  if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
    try {
      await navigator.clipboard.writeText(text)
      return true
    } catch {
      // 权限受限时尝试降级复制
    }
  }

  try {
    const tempTextarea = document.createElement('textarea')
    tempTextarea.value = text
    tempTextarea.setAttribute('readonly', 'true')
    tempTextarea.style.position = 'fixed'
    tempTextarea.style.top = '-9999px'
    tempTextarea.style.left = '-9999px'
    tempTextarea.style.opacity = '0'
    document.body.appendChild(tempTextarea)
    tempTextarea.select()
    const copied = document.execCommand('copy')
    document.body.removeChild(tempTextarea)
    return copied
  } catch {
    return false
  }
}

/**
 * 纯 TypeScript 实现 RFC 2104 HMAC-SHA1。
 */
function hmacSha1(key: Uint8Array, message: Uint8Array): Uint8Array {
  const blockSize = 64
  const keyBlock = new Uint8Array(blockSize)
  const normalizedKey = key.length > blockSize ? sha1(key) : key
  keyBlock.set(normalizedKey)

  const innerPad = new Uint8Array(blockSize + message.length)
  const outerPad = new Uint8Array(blockSize + 20)

  for (let i = 0; i < blockSize; i++) {
    innerPad[i] = keyBlock[i] ^ 0x36
    outerPad[i] = keyBlock[i] ^ 0x5c
  }
  innerPad.set(message, blockSize)

  const innerHash = sha1(innerPad)
  outerPad.set(innerHash, blockSize)
  return sha1(outerPad)
}

/**
 * 纯 TypeScript 实现 FIPS 180-4 SHA-1 哈希算法。
 */
function sha1(message: Uint8Array): Uint8Array {
  const msgLen = message.length
  const totalLen = Math.ceil((msgLen + 9) / 64) * 64
  const padded = new Uint8Array(totalLen)
  padded.set(message)
  padded[msgLen] = 0x80

  // 写入 64 位大端比特长度
  const bitLenHigh = Math.floor((msgLen * 8) / 0x100000000)
  const bitLenLow = (msgLen * 8) >>> 0
  const view = new DataView(padded.buffer)
  view.setUint32(totalLen - 8, bitLenHigh, false)
  view.setUint32(totalLen - 4, bitLenLow, false)

  let h0 = 0x67452301
  let h1 = 0xefcdab89
  let h2 = 0x98badcfe
  let h3 = 0x10325476
  let h4 = 0xc3d2e1f0

  const w = new Uint32Array(80)

  for (let offset = 0; offset < totalLen; offset += 64) {
    for (let i = 0; i < 16; i++) {
      w[i] = view.getUint32(offset + i * 4, false)
    }
    for (let i = 16; i < 80; i++) {
      w[i] = rotl32(w[i - 3] ^ w[i - 8] ^ w[i - 14] ^ w[i - 16], 1)
    }

    let a = h0
    let b = h1
    let c = h2
    let d = h3
    let e = h4

    for (let i = 0; i < 80; i++) {
      let f: number
      let k: number
      if (i < 20) {
        f = (b & c) | (~b & d)
        k = 0x5a827999
      } else if (i < 40) {
        f = b ^ c ^ d
        k = 0x6ed9eba1
      } else if (i < 60) {
        f = (b & c) | (b & d) | (c & d)
        k = 0x8f1bbcdc
      } else {
        f = b ^ c ^ d
        k = 0xca62c1d6
      }

      const temp = (rotl32(a, 5) + f + e + k + w[i]) >>> 0
      e = d
      d = c
      c = rotl32(b, 30)
      b = a
      a = temp
    }

    h0 = (h0 + a) >>> 0
    h1 = (h1 + b) >>> 0
    h2 = (h2 + c) >>> 0
    h3 = (h3 + d) >>> 0
    h4 = (h4 + e) >>> 0
  }

  const out = new Uint8Array(20)
  const outView = new DataView(out.buffer)
  outView.setUint32(0, h0, false)
  outView.setUint32(4, h1, false)
  outView.setUint32(8, h2, false)
  outView.setUint32(12, h3, false)
  outView.setUint32(16, h4, false)
  return out
}

/**
 * 32 位无符号循环左移。
 */
function rotl32(value: number, shift: number): number {
  return ((value << shift) | (value >>> (32 - shift))) >>> 0
}
