import { BaseSideService } from '@zeppos/zml/base-side'

const LOCAL_STATUS_URL = 'http://127.0.0.1:8766/status'

AppSideService(
  BaseSideService({
    onInit() {
      console.log('HP Monitor Side Service initialized')
    },

    onRequest(req, res) {
      if (req && req.method === 'GET_PHONE_STATUS') {
        this.handleGetStatus(res)
      } else {
        res(null, { ok: false, error: 'Unknown method' })
      }
    },

    async handleGetStatus(res) {
      try {
        const response = await fetch({
          url: LOCAL_STATUS_URL,
          method: 'GET'
        })

        if (response.status && response.status >= 400) {
          res(null, { ok: false, error: 'HTTP ' + response.status })
          return
        }

        let body = null
        if (typeof response.body === 'string') {
          body = JSON.parse(response.body)
        } else if (response.body && typeof response.body === 'object') {
          body = response.body
        }

        if (!body) {
          res(null, { ok: false, error: 'Data HP kosong' })
          return
        }

        res(null, { ok: true, data: body })
      } catch (err) {
        res(null, { ok: false, error: 'APK HP belum aktif' })
      }
    },

    onRun() {},
    onDestroy() {}
  })
)
