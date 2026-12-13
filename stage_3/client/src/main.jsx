import { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { Bell, LogOut, Map as MapIcon, RefreshCw, UserRound } from 'lucide-react'
import '@fontsource/alegreya/latin-600.css'
import '@fontsource/alegreya/cyrillic-600.css'
import '@fontsource/alegreya/latin-700.css'
import '@fontsource/alegreya/cyrillic-700.css'
import '@fontsource/pt-sans/latin-400.css'
import '@fontsource/pt-sans/cyrillic-400.css'
import '@fontsource/pt-sans/latin-700.css'
import '@fontsource/pt-sans/cyrillic-700.css'
import { api, byId, collections, districtList, options, Portal, post, roles, tabs, useLoad, warehouseNames } from './api'
import { Dialog, Field, Load, Message } from './ui'
import { Town } from './Town'
import { Personal, Visits } from './Visits'
import { Quarantine, Relocations, Audit, Roles } from './City'
import { Research } from './Research'
import { Supplies, Trips, Batches } from './Logistics'
import './style.css'

const pages = {
  map: ['Карта города', Town], personal: ['Личный кабинет', Personal],
  quarantine: ['Карантин', Quarantine], visits: ['Приёмы', Visits], supplies: ['Снабжение', Supplies],
  trips: ['Рейсы', Trips], research: ['Исследования', Research], batches: ['Партии мяса', Batches],
  relocations: ['Переселение', Relocations], audit: ['Журнал', Audit], roles: ['Роли', Roles],
}
const work = {
  coordinator: ['quarantine', 'supplies', 'trips', 'research', 'relocations', 'audit'],
  doctor: ['visits', 'quarantine', 'research', 'batches', 'supplies'],
  storekeeper: ['supplies', 'trips', 'batches'],
  courier: ['trips'],
  admin: ['roles'],
}

function Auth({ mode, open, onLogin, expired }) {
  const signup = mode === 'register'
  const regions = useLoad(() => signup ? api('/public/districts').then(districtList) : Promise.resolve([]), [mode])
  const action = signup ? 'Зарегистрироваться' : 'Войти'
  async function submit(data) {
    if (signup && !data.districtId) throw new Error('Выберите район проживания.')
    if (signup) await post('/auth/register', data)
    onLogin(await post('/auth/login', { login: data.login, password: data.password, rememberMe: !!data.rememberMe }))
  }
  return <Dialog key={mode} title={signup ? 'Регистрация жителя' : 'Вход в систему'}
    className="auth" close={() => open(null)} submit={submit} confirm={action} busyText="Проверка…"
    footer={<div className="switch">{signup ? 'Уже есть учётная запись?' : 'Нет учётной записи?'}
      <button type="button" className="link" onClick={() => open(signup ? 'login' : 'register')}>
        {signup ? 'Войти' : 'Регистрация'}
      </button></div>}>
    {expired && !signup && <p className="muted">Сеанс завершён. Войдите снова.</p>}
    {signup && <>
      <Field name="name" label="Имя и фамилия" autoComplete="name" maxLength={200}/>
      <Load query={regions}>{rows => <Field label="Район проживания" name="districtId"
        options={[['', 'Выберите район'], ...options(rows, 'districtId')]}/>}</Load>
    </>}
    <Field name="login" label="Логин" maxLength={64} autoComplete="username"
      pattern={signup ? '[A-Za-z0-9_.\\-]+' : undefined} title="Латинские буквы, цифры, точка, дефис или подчёркивание"/>
    <Field name="password" label="Пароль" type="password" autoComplete={signup ? 'new-password' : 'current-password'}
      minLength={signup ? 10 : 1} maxLength={72} placeholder={signup ? 'Не менее 10 символов' : ''}/>
    {!signup && <label className="remember">
      <input type="checkbox" name="rememberMe"/>
      <span>Запомнить меня на 30 дней<small>Только на личном устройстве</small></span>
    </label>}
  </Dialog>
}

function useSession(session, expire) {
  useEffect(() => {
    if (!session) return
    const idle = session.idleSeconds * 1000
    let timer, ping, lastCheck, closed = false
    const reset = () => {
      lastCheck = Date.now()
      clearTimeout(timer)
      clearTimeout(ping)
      if (idle) timer = setTimeout(expire, idle)
    }
    const check = async () => {
      lastCheck = Date.now()
      try {
        const current = await api('/auth/session')
        if (closed) return
        if (!current) return expire()
        if (current.userId !== session.userId) return window.location.reload()
      } catch {
        // При потере связи оставляем прежний срок сеанса.
      }
    }
    const activity = () => {
      clearTimeout(ping)
      const deadline = lastCheck + Math.min(60000, idle / 4)
      ping = setTimeout(check, Math.min(1500, Math.max(0, deadline - Date.now())))
    }
    const events = idle ? ['pointerdown', 'keydown', 'input', 'wheel'] : []
    events.forEach(name => window.addEventListener(name, activity, { passive: true }))
    window.addEventListener('session-active', reset)
    window.addEventListener('session-expired', expire)
    reset()
    return () => {
      closed = true
      clearTimeout(timer)
      clearTimeout(ping)
      events.forEach(name => window.removeEventListener(name, activity))
      window.removeEventListener('session-active', reset)
      window.removeEventListener('session-expired', expire)
    }
  }, [session])
}

function App({ initialSession }) {
  const [session, setSession] = useState(initialSession)
  const [auth, setAuth] = useState(null)
  const [page, setPage] = useState('map')
  const [revision, setRevision] = useState(0)
  const [message, setMessage] = useState('')
  const [expired, setExpired] = useState(false)
  const refresh = text => {
    setRevision(n => n + 1)
    if (text) setMessage(text)
  }
  function reset(timeout) {
    setSession(null)
    setExpired(timeout)
    setPage('map')
    setAuth(timeout ? 'login' : null)
    setMessage('')
  }
  async function logout() {
    try {
      await post('/auth/logout')
      tabs.postMessage('logout')
      reset(false)
    } catch (e) {
      setMessage('Не удалось выйти. ' + e.message)
    }
  }
  useSession(session, () => reset(true))
  useEffect(() => {
    if (!message) return
    const t = setTimeout(() => setMessage(''), 3500)
    return () => clearTimeout(t)
  }, [message])
  useEffect(() => {
    const sync = () => { if (!document.querySelector('dialog[open]')) setRevision(n => n + 1) }
    window.addEventListener('focus', sync)
    return () => window.removeEventListener('focus', sync)
  }, [])
  return <>
    <Workspace key={session?.userId || 'guest'} {...{ session, page, setPage, revision, refresh, setAuth, logout }}/>
    {auth && <Auth mode={auth} expired={expired} open={mode => { setAuth(mode); setExpired(false) }} onLogin={value => {
      tabs.postMessage('login')
      setSession(value)
      setAuth(null)
      setExpired(false)
      setPage('personal')
    }}/>}
    {message && <Message text={message}/>}
  </>
}

function Workspace({ session, page, setPage, revision, refresh, setAuth, logout }) {
  const query = useLoad(async () => {
    const user = session ? await api('/me') : null
    if (session && user.userId !== session.userId) return window.location.reload()
    const role = user?.role
    const logistics = ['doctor', 'coordinator', 'storekeeper', 'courier'].includes(role)
    const data = await collections({
      regions: '/public/map', notifications: user && '/me/notifications',
      people: ['doctor', 'coordinator', 'admin'].includes(role) && '/users',
      types: logistics && '/resources', warehouses: logistics && '/warehouses',
    })
    data.regions = districtList(data.regions)
    for (const w of data.warehouses) w.name = warehouseNames[w.name] || w.name
    for (const r of data.types) if (r.unit === 'упаковка') r.unit = 'уп.'
    return { ...data, user, role, region: byId(data.regions, 'districtId'), person: byId(data.people, 'userId'),
      resource: byId(data.types, 'resourceTypeId'), warehouse: byId(data.warehouses, 'warehouseId') }
  }, [revision])
  const { user, role, notifications } = query.data || {}
  const unread = notifications?.filter(x => !x.readAt).length
  const [title, Page] = pages[page]
  function go(next) {
    setPage(next)
    refresh()
    window.scrollTo(0, 0)
  }
  const nav = (id, label) => <button key={id} className="nav-item" onClick={() => go(id)}
    aria-current={page === id ? 'page' : undefined}>{label || pages[id][0]}</button>
  useEffect(() => { document.title = title + ' · Город-на-Горхоне' }, [title])
  return <Portal.Provider value={{ ...query.data, go, revision, refresh }}>
    <header className="bar">
      <div className="bar-inner">
        <button className="brand" onClick={() => go('map')} aria-label="На карту города">
          <img src="/art/logo.png" alt="Pathologic 2"/>
        </button>
        <nav aria-label="Разделы">
          {nav('map', <><MapIcon size={18}/>Карта города</>)}
          {work[role]?.map(id => nav(id))}
        </nav>
        <div className="account">
          {user ? <>
            <button type="button" className="profile" onClick={() => go('personal')} aria-current={page === 'personal' ? 'page' : undefined}>
              <span className="bell"><Bell size={20}/>{unread > 0 && <b>{unread}</b>}</span>
              <span>{user.name === roles[role] ? 'Личный кабинет' : user.name}<small>{roles[role]}</small></span>
            </button>
            <button className="icon" title="Выйти" aria-label="Выйти" onClick={() => logout()}><LogOut size={19}/></button>
          </> : !session && <>
            <button className="quiet" onClick={() => setAuth('register')}>Регистрация</button>
            <button className="primary" onClick={() => setAuth('login')}><UserRound size={17}/>Войти</button>
          </>}
        </div>
      </div>
    </header>
    <main className={page === 'map' ? 'map-page' : 'workspace'}>
      <Load query={query}>{() => <Page key={page}/>}</Load>
      {user && page !== 'map' && <button className="link reload" onClick={() => refresh('Данные обновлены')}><RefreshCw size={15}/>Обновить</button>}
    </main>
  </Portal.Provider>
}

function Startup() {
  const query = useLoad(async () => ({ session: await api('/auth/session') }), [])
  return <Load query={query}>{data => <App initialSession={data.session}/>}</Load>
}

createRoot(document.getElementById('root')).render(<Startup/>)
