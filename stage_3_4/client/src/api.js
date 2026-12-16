import { createContext, useContext, useEffect, useState } from 'react'

export const Portal = createContext(null)
export const usePortal = () => useContext(Portal)
export const tabs = new BroadcastChannel('pathologic')
tabs.onmessage = event => {
  if (event.data === 'activity') window.dispatchEvent(new Event('session-active'))
  else window.location.reload()
}

export async function api(path, body, method = body === undefined ? 'GET' : 'POST') {
  const headers = {}
  if (method !== 'GET') {
    const csrf = document.cookie.split('; ').find(item => item.startsWith('XSRF-TOKEN='))
    if (csrf) headers['X-XSRF-TOKEN'] = csrf.split('=')[1]
  }
  if (body != null) headers['Content-Type'] = 'application/json'
  let response
  try {
    response = await fetch('/api' + path, { method, headers, body: body == null ? null : JSON.stringify(body) })
  } catch {
    throw new Error('Нет связи с сервером. Проверьте подключение и повторите попытку.')
  }
  if (response.status === 401 && !path.startsWith('/auth/')) {
    window.dispatchEvent(new Event('session-expired'))
  }
  const value = await response.json().catch(() => null)
  if (response.ok && !path.startsWith('/public/') && (!path.startsWith('/auth/') || path === '/auth/session' && value)) {
    window.dispatchEvent(new Event('session-active'))
    tabs.postMessage('activity')
  }
  if (response.ok) return value
  if (response.status === 403 && !value) throw new Error('Обновите страницу и повторите попытку.')
  if (response.status >= 500) throw new Error('Сервис временно недоступен. Повторите попытку позже.')
  throw new Error(value?.message || (response.status === 401 ? 'Войдите в систему ещё раз.' : 'Не удалось выполнить операцию.'))
}

export const post = (path, body) => api(path, body, 'POST')

export function useLoad(load, deps) {
  const [data, setData] = useState()
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  useEffect(() => {
    let current = true
    setError('')
    load().then(result => { if (current) setData(result) })
      .catch(e => { if (current) setError(e.message) })
    return () => { current = false }
  }, [...deps, retry])
  return { data, error, reload: () => setRetry(n => n + 1) }
}

export function collections(paths) {
  return Promise.all(Object.entries(paths).map(async ([name, path]) =>
    [name, path ? await api(path) : []]
  )).then(Object.fromEntries)
}

export const roles = {
  resident: 'Житель', doctor: 'Врач', coordinator: 'Координатор',
  storekeeper: 'Кладовщик', courier: 'Курьер', admin: 'Администратор',
}
const districts = { 'Заводской': 'Заводы', 'Каменный': 'Площадь Мост' }
export const districtList = rows => rows
  .map(row => ({ ...row, name: districts[row.name] || row.name }))
  .sort((a, b) => a.name.localeCompare(b.name, 'ru'))
export const warehouseNames = { 'Склад Заводского': 'Склад Заводов', 'Склад Каменного': 'Склад на площади Мост' }
export const date = value => value ? new Date(value).toLocaleString('ru-RU', {
  day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit'
}) : ''
export const amount = value => Number(value).toLocaleString('ru-RU', { maximumFractionDigits: 3 })
export const options = (data, id, label = x => x.name) => data.map(x => [x[id], label(x)])
export const userLabel = x => x.name + ' · ' + roles[x.role] + ' №' + x.userId
export const health = { healthy: 'Здоров', suspected: 'Подозрение на болезнь', ill: 'Болен' }
export const states = { safe: 'Благополучный', infected: 'Заражён', recovering: 'Восстанавливается' }
export const results = { positive: 'Положительный', negative: 'Отрицательный', uncertain: 'Неопределённый' }
export const kinds = { station: 'На станцию', abattoir: 'На бойню', district: 'Доставка в район' }
export const byId = (rows, key) => Object.fromEntries(rows.map(row => [row[key], row]))

export const operations = {
  ROLE: 'Смена роли', REQUEST: 'Запрос экспедиции', PLAN: 'Планирование экспедиции',
  ASSIGN: 'Назначение рейса', REOPEN: 'Возврат заявки', RESET_PERMISSION: 'Смена района',
  INSERT: 'Создание', REGISTER: 'Регистрация', UPDATE: 'Изменение', FINISH: 'Завершение',
  INSPECT: 'Проверка', REJECT: 'Отклонение', CANCEL: 'Отмена', LOST: 'Утрата груза',
  ACCEPT: 'Принятие рейса', DEPART: 'Отправление', DISPATCH: 'Выдача груза', CARGO: 'Комплектация',
  EXIT_PERMISSION: 'Изменение разрешения', in_progress: 'Отправление', cancelled: 'Отмена', READ: 'Прочтение',
}
