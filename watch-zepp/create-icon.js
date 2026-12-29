const fs = require('fs')
const path = require('path')
const zlib = require('zlib')

const outDir = path.join(__dirname, 'assets', 'bip-6')
const outFile = path.join(outDir, 'icon.png')
fs.mkdirSync(outDir, { recursive: true })

const w = 96
const h = 96
const raw = Buffer.alloc((w * 4 + 1) * h)

for (let y = 0; y < h; y++) {
  const rowStart = y * (w * 4 + 1)
  raw[rowStart] = 0
  for (let x = 0; x < w; x++) {
    const px = rowStart + 1 + x * 4
    const dx = x - 48
    const dy = y - 48
    const inCircle = dx * dx + dy * dy <= 44 * 44
    const inPhone = Math.abs(dx) <= 16 && Math.abs(dy) <= 26
    const inScreen = Math.abs(dx) <= 12 && dy >= -20 && dy <= 16

    if (!inCircle) {
      raw[px] = 0
      raw[px + 1] = 0
      raw[px + 2] = 0
      raw[px + 3] = 0
    } else if (inScreen) {
      raw[px] = 48
      raw[px + 1] = 209
      raw[px + 2] = 88
      raw[px + 3] = 255
    } else if (inPhone) {
      raw[px] = 255
      raw[px + 1] = 255
      raw[px + 2] = 255
      raw[px + 3] = 255
    } else {
      raw[px] = 17
      raw[px + 1] = 26
      raw[px + 2] = 43
      raw[px + 3] = 255
    }
  }
}

const crcTable = new Uint32Array(256)
for (let n = 0; n < 256; n++) {
  let c = n
  for (let k = 0; k < 8; k++) {
    c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
  }
  crcTable[n] = c >>> 0
}
function crc32(buf) {
  let c = 0xffffffff
  for (let i = 0; i < buf.length; i++) {
    c = crcTable[(c ^ buf[i]) & 0xff] ^ (c >>> 8)
  }
  return (c ^ 0xffffffff) >>> 0
}
function chunk(type, data) {
  const typeBuf = Buffer.from(type, 'ascii')
  const lenBuf = Buffer.alloc(4)
  lenBuf.writeUInt32BE(data.length, 0)
  const crcBuf = Buffer.alloc(4)
  crcBuf.writeUInt32BE(crc32(Buffer.concat([typeBuf, data])), 0)
  return Buffer.concat([lenBuf, typeBuf, data, crcBuf])
}

const ihdr = Buffer.alloc(13)
ihdr.writeUInt32BE(w, 0)
ihdr.writeUInt32BE(h, 4)
ihdr[8] = 8
ihdr[9] = 6

const png = Buffer.concat([
  Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
  chunk('IHDR', ihdr),
  chunk('IDAT', zlib.deflateSync(raw)),
  chunk('IEND', Buffer.alloc(0))
])

fs.writeFileSync(outFile, png)
console.log('Icon berhasil dibuat:', outFile)
