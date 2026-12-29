import { BasePage } from '@zeppos/zml/base-page'
import { createWidget, widget, align, prop, text_style } from '@zos/ui'
import { getDeviceInfo } from '@zos/device'

let SCREEN_W = 390
let SCREEN_H = 450
try {
  const info = getDeviceInfo()
  if (info && info.width > 0) SCREEN_W = info.width
  if (info && info.height > 0) SCREEN_H = info.height
} catch (e) {}

function s(v) {
  return Math.round((v * SCREEN_W) / 390)
}

function formatMb(mb) {
  if (mb < 0) return 'Izin belum aktif'
  if (mb >= 1024) return (mb / 1024).toFixed(2) + ' GB'
  return Math.round(mb) + ' MB'
}

function barsText(bars, maxBars) {
  if (bars < 0) return '--'
  let out = ''
  for (let i = 0; i < maxBars; i++) {
    out += i < bars ? '▮' : '▯'
  }
  return out
}

Page(
  BasePage({
    state: {
      timer: null,
      wStatus: null,
      wBatPct: null,
      wBatSub: null,
      wBatFill: null,
      wWifiTitle: null,
      wWifiSub: null,
      wDataMain: null,
      wDataSub: null,
      wExtra: null
    },

    build() {
      // Background AMOLED
      createWidget(widget.FILL_RECT, {
        x: 0,
        y: 0,
        w: SCREEN_W,
        h: SCREEN_H,
        color: 0x05080f
      })

      // Header
      createWidget(widget.TEXT, {
        x: s(18),
        y: s(18),
        w: s(200),
        h: s(32),
        color: 0xffffff,
        text_size: s(22),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text: 'HP Monitor'
      })

      this.state.wStatus = createWidget(widget.TEXT, {
        x: s(18),
        y: s(52),
        w: SCREEN_W - s(36),
        h: s(22),
        color: 0x8fa3bf,
        text_size: s(14),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text: 'Menghubungkan ke HP...'
      })

      const cardX = s(14)
      const cardW = SCREEN_W - s(28)

      // 1. KARTU BATERAI HP
      const batY = s(82)
      const batH = s(92)
      createWidget(widget.FILL_RECT, {
        x: cardX,
        y: batY,
        w: cardW,
        h: batH,
        radius: s(16),
        color: 0x111a2b
      })

      createWidget(widget.TEXT, {
        x: cardX + s(14),
        y: batY + s(8),
        w: s(140),
        h: s(22),
        color: 0x8fa3bf,
        text_size: s(14),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text: 'BATERAI HP'
      })

      this.state.wBatPct = createWidget(widget.TEXT, {
        x: cardX + s(14),
        y: batY + s(30),
        w: s(120),
        h: s(42),
        color: 0x30d158,
        text_size: s(34),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text: '--%'
      })

      this.state.wBatSub = createWidget(widget.TEXT, {
        x: cardX + s(136),
        y: batY + s(34),
        w: cardW - s(150),
        h: s(36),
        color: 0xd7e3f4,
        text_size: s(15),
        align_h: align.RIGHT,
        align_v: align.CENTER_V,
        text_style: text_style.WRAP,
        text: 'Memuat...'
      })

      // Bar baterai
      const barW = cardW - s(28)
      createWidget(widget.FILL_RECT, {
        x: cardX + s(14),
        y: batY + s(76),
        w: barW,
        h: s(7),
        radius: s(3),
        color: 0x1e2c44
      })
      this.state.wBatFill = createWidget(widget.FILL_RECT, {
        x: cardX + s(14),
        y: batY + s(76),
        w: 0,
        h: s(7),
        radius: s(3),
        color: 0x30d158
      })

      // 2. KARTU WIFI & SINYAL
      const netY = batY + batH + s(10)
      const netH = s(88)
      createWidget(widget.FILL_RECT, {
        x: cardX,
        y: netY,
        w: cardW,
        h: netH,
        radius: s(16),
        color: 0x111a2b
      })

      createWidget(widget.TEXT, {
        x: cardX + s(14),
        y: netY + s(8),
        w: s(200),
        h: s(20),
        color: 0x7ab8ff,
        text_size: s(14),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text: 'JARINGAN & WIFI'
      })

      this.state.wWifiTitle = createWidget(widget.TEXT, {
        x: cardX + s(14),
        y: netY + s(30),
        w: cardW - s(28),
        h: s(28),
        color: 0xffffff,
        text_size: s(18),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text_style: text_style.ELLIPSIS,
        text: '--'
      })

      this.state.wWifiSub = createWidget(widget.TEXT, {
        x: cardX + s(14),
        y: netY + s(60),
        w: cardW - s(28),
        h: s(22),
        color: 0x9fb3c8,
        text_size: s(14),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text_style: text_style.ELLIPSIS,
        text: '--'
      })

      // 3. KARTU KUOTA / PEMAKAIAN DATA
      const dataY = netY + netH + s(10)
      const dataH = s(88)
      createWidget(widget.FILL_RECT, {
        x: cardX,
        y: dataY,
        w: cardW,
        h: dataH,
        radius: s(16),
        color: 0x111a2b
      })

      createWidget(widget.TEXT, {
        x: cardX + s(14),
        y: dataY + s(8),
        w: s(220),
        h: s(20),
        color: 0xffc107,
        text_size: s(14),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text: 'PAKET DATA SELULER'
      })

      this.state.wDataMain = createWidget(widget.TEXT, {
        x: cardX + s(14),
        y: dataY + s(30),
        w: cardW - s(28),
        h: s(28),
        color: 0xffffff,
        text_size: s(18),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text_style: text_style.ELLIPSIS,
        text: '--'
      })

      this.state.wDataSub = createWidget(widget.TEXT, {
        x: cardX + s(14),
        y: dataY + s(60),
        w: cardW - s(28),
        h: s(22),
        color: 0x9fb3c8,
        text_size: s(14),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text_style: text_style.ELLIPSIS,
        text: '--'
      })

      // 4. INFO TAMBAHAN BAWAH
      this.state.wExtra = createWidget(widget.TEXT, {
        x: s(18),
        y: dataY + dataH + s(12),
        w: SCREEN_W - s(36),
        h: s(28),
        color: 0x7d8fa8,
        text_size: s(14),
        align_h: align.CENTER_H,
        align_v: align.CENTER_V,
        text: 'Dering: --  •  Memori: --'
      })

      this.fetchStatus()
      this.state.timer = setInterval(() => {
        this.fetchStatus()
      }, 5000)
    },

    onDestroy() {
      if (this.state.timer) {
        clearInterval(this.state.timer)
        this.state.timer = null
      }
    },

    fetchStatus() {
      this.request({ method: 'GET_PHONE_STATUS' }, { timeout: 4000 })
        .then((res) => {
          if (res && res.ok && res.data) {
            this.renderData(res.data)
          } else {
            const err = res && res.error ? res.error : 'Gagal'
            this.state.wStatus.setProperty(prop.TEXT, err)
          }
        })
        .catch(() => {
          this.state.wStatus.setProperty(prop.TEXT, 'HP tidak terhubung')
        })
    },

    renderData(d) {
      this.state.wStatus.setProperty(prop.TEXT, 'Terhubung  •  Live 5 dtk')

      // Baterai
      const pct = typeof d.batteryPct === 'number' ? d.batteryPct : -1
      const batColor = pct <= 20 ? 0xff453a : pct <= 45 ? 0xff9f0a : 0x30d158
      this.state.wBatPct.setProperty(prop.TEXT, pct >= 0 ? pct + '%' : '--%')
      this.state.wBatPct.setProperty(prop.COLOR, batColor)

      const maxBarW = SCREEN_W - s(28) - s(28)
      const fillW = pct >= 0 ? Math.round((maxBarW * Math.min(100, pct)) / 100) : 0
      this.state.wBatFill.setProperty(prop.W, fillW)
      this.state.wBatFill.setProperty(prop.COLOR, batColor)

      const chgLabel = d.charging ? 'Charging' + (d.plugType ? ' (' + d.plugType + ')' : '') : 'Tidak dicas'
      const tempLabel = typeof d.batteryTempC === 'number' ? d.batteryTempC.toFixed(1) + '°C' : ''
      this.state.wBatSub.setProperty(prop.TEXT, chgLabel + (tempLabel ? '\n' + tempLabel : ''))

      // WiFi & Seluler
      if (d.netMode === 'WiFi') {
        this.state.wWifiTitle.setProperty(prop.TEXT, 'WiFi: ' + (d.wifiSsid || 'Terhubung'))
        const wifiBarStr = barsText(d.wifiBars, 4)
        this.state.wWifiSub.setProperty(
          prop.TEXT,
          wifiBarStr + '  ' + d.wifiRssi + ' dBm  •  ' + d.wifiSpeedMbps + ' Mbps'
        )
      } else {
        this.state.wWifiTitle.setProperty(
          prop.TEXT,
          (d.operator || 'Seluler') + ' (' + (d.cellType || '-') + ')'
        )
        const cellBarStr = barsText(d.cellBars, 4)
        const wifiState = d.wifiEnabled ? 'WiFi On' : 'WiFi Off'
        this.state.wWifiSub.setProperty(prop.TEXT, 'Sinyal: ' + cellBarStr + '  •  ' + wifiState)
      }

      // Data / Kuota
      if (!d.usageGranted) {
        this.state.wDataMain.setProperty(prop.TEXT, 'Izin Usage belum aktif')
        this.state.wDataSub.setProperty(prop.TEXT, 'Aktifkan di APK HP Monitor')
      } else {
        const todayText = 'Hari ini: ' + formatMb(d.mobileTodayMb)
        this.state.wDataMain.setProperty(prop.TEXT, todayText)

        const monthGb = d.mobileMonthMb / 1024
        if (d.quotaLimitGb > 0) {
          const leftGb = Math.max(0, d.quotaLimitGb - monthGb)
          this.state.wDataSub.setProperty(
            prop.TEXT,
            'Sisa ~' + leftGb.toFixed(1) + ' GB / ' + d.quotaLimitGb + ' GB'
          )
        } else {
          this.state.wDataSub.setProperty(
            prop.TEXT,
            'Bulan ini: ' + formatMb(d.mobileMonthMb) + '  •  WiFi: ' + formatMb(d.wifiTodayMb)
          )
        }
      }

      // Extra
      this.state.wExtra.setProperty(
        prop.TEXT,
        'Dering: ' + (d.ringerMode || '-') + '  •  Sisa: ' + (d.storageFreeGb || '-') + ' GB'
      )
    }
  })
)
