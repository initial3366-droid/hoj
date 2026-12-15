import axios from 'axios'
import Vue from 'vue'
import mMessage from '@/common/message'
import router from '@/router'
import store from "@/store"
import i18n from '@/i18n'
Vue.prototype.$http = axios

const isMobile = /ipad|iphone|midp|rv:1.2.3.4|ucweb|android|windows ce|windows mobile/.test(navigator.userAgent.toLowerCase());


// 请求超时时间
axios.defaults.timeout = 90000;

// Keep the existing Spring query contract for arrays, dates and nested filters.
axios.defaults.paramsSerializer = {
  serialize(params) {
    if (params instanceof URLSearchParams) return params.toString()
    const result = new URLSearchParams()
    for (const [key, value] of Object.entries(params)) {
      if (value == null) continue
      const multiple = Array.isArray(value)
      for (const item of multiple ? value : [value]) {
        const encoded = item instanceof Date ? item.toISOString()
          : item != null && typeof item === 'object' ? JSON.stringify(item) : item
        result.append(multiple ? key + '[]' : key, encoded)
      }
    }
    return result.toString()
  }
}

function notify(message) {
  mMessage.error(message)
  if (!isMobile) Vue.prototype.$notify.error({
    title: i18n.t('m.Error'), message, duration: 5000, offset: 50
  })
}

function refresh({ headers }) {
  if (headers['refresh-token']) store.commit('changeUserToken', headers.authorization)
}

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token && !['/api/login', '/api/admin/login'].includes(config.url)) {
    config.headers.Authorization = token
  }
  config.headers['Url-Type'] = config.url.split('/')[2] === 'admin' ? 'admin' : 'general'
  return config
}, error => {
  notify(error.response?.data?.msg || error.message)
  return Promise.reject(error)
})

axios.interceptors.response.use(response => {
  refresh(response)
  const { status, msg } = response.data
  if (status === 200 || status == null) return response
  notify(msg)
  return Promise.reject(response)
}, error => {
  const response = error.response
  if (!response) {
    const timeout = error.code === 'ECONNABORTED' || error.message.includes('timeout')
    mMessage.error(i18n.t(timeout ? 'm.Request_timed_out_please_try_again_later'
      : 'm.Network_error_abnormal_link_with_server_please_try_again_later'))
    return Promise.reject(error)
  }
  refresh(response)
  const { data, status, config } = response
  if (data instanceof Blob) return response
  if (status === 404) {
    mMessage.error(i18n.t('m.Query_error_unable_to_find_the_resource_to_request'))
  } else if (data?.msg) {
    notify(data.msg)
  } else if (data && status !== 401 && status !== 403) {
    mMessage.error(i18n.t('m.Server_error_please_refresh_again'))
  }
  if (status === 401) {
    if (config.headers['Url-Type'] === 'admin') router.push('/admin/login')
    else store.commit('changeModalStatus', { mode: 'Login', visible: true })
    store.commit('clearUserInfoAndToken')
  } else if (status === 403) {
    store.dispatch('refreshUserAuthInfo').then(() => {
      if (config.url.startsWith('/api/admin')) router.push('/admin')
    })
  }
  return Promise.reject(error)
})

export default function ajax(url, method, { params = {}, data = {} } = {}) {
  return axios({ url, method, params, data })
}

// Endpoint factories keep query strings and JSON bodies distinct.
function endpoint(method, key) {
  return (path, select = value => value) => (...args) =>
    ajax('/api/' + path, method, { [key]: select(...args) })
}

export const get = endpoint('get', 'params')
export const remove = endpoint('delete', 'params')
export const post = endpoint('post', 'data')
export const put = endpoint('put', 'data')
