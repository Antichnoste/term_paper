import { useEffect, useRef, useState } from 'react'
import { AlertCircle, Check, ChevronDown, X } from 'lucide-react'
import { date, operations, usePortal } from './api'

export function LastAction({ action }) {
  const { person } = usePortal()
  if (!action) return null
  const name = person[action.userId]?.name || 'Сотрудник'
  return <small>{operations[action.operation] || action.operation}: {name} №{action.userId} · {date(action.createdAt)}</small>
}

const statuses = {
  new: 'Новая', assigned: 'Назначен рейс', accepted: 'Принят курьером', in_transit: 'В пути',
  delivered: 'Доставлено', rejected: 'Отклонено', cancelled: 'Отменено', planned: 'Запланировано',
  scheduled: 'Назначен', completed: 'Завершено', returned: 'Возврат на склад', lost: 'Груз утрачен',
  in_progress: 'В работе', approved: 'Допущено', active: 'Действует', closed: 'Закрыт',
  pending: 'Ждёт проверки', received: 'Принято на склад', requested: 'Ждёт решения',
}

export function Status({ value, children }) {
  return <span className={'status ' + value}>{children || statuses[value]}</span>
}

export function Load({ query, children }) {
  if (query.error) return <div className="notice" role="alert">
    <AlertCircle size={19}/>{query.error}<button className="link" onClick={query.reload}>Повторить</button>
  </div>
  if (!query.data) return <p role="status" className="muted">Загрузка…</p>
  return children(query.data)
}

export function Heading({ title, children }) {
  return <div className="heading"><h1>{title}</h1><div className="actions">{children}</div></div>
}

export function Card({ title, meta, status, children, actions }) {
  return <article className="record">
    <header><div>{meta && <p className="meta">{meta}</p>}<h3>{title}</h3></div>{status}</header>
    {children}
    {actions && <div className="actions">{actions}</div>}
  </article>
}

export function Empty({ children }) {
  return <p className="empty">{children}</p>
}

export function Field({ label, name, multiline, options, required = true, ...rest }) {
  const props = { name, required, ...rest }
  return <label className="field">{label}
    {options ? <span className="select">
      <select {...props}>
        {options.map(([value, text]) => <option key={value} value={value}>{text}</option>)}
      </select><ChevronDown size={16}/>
    </span> : multiline ? <textarea rows={3} {...props}/> : <input {...props}/>}
  </label>
}

export function Dialog({ title, close, submit, confirm, busyText = 'Сохранение…', children, footer, className = '' }) {
  const ref = useRef(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => {
    const dialog = ref.current
    dialog.showModal()
    return () => dialog.close()
  }, [])
  async function save(event) {
    event.preventDefault()
    if (busy) return
    const values = {}
    for (const [key, val] of new FormData(event.currentTarget)) {
      if (key !== 'password' && !val.trim() && event.currentTarget.elements.namedItem(key)?.required) {
        setError('Заполните обязательные поля.')
        return
      }
      values[key] = key.endsWith('Id') || key === 'quantity' ? Number(val) : key === 'password' ? val : val.trim()
    }
    setBusy(true)
    setError('')
    try { await submit(values) }
    catch (e) { setError(e.message) }
    finally { setBusy(false) }
  }
  return <dialog ref={ref} className={className} aria-label={title} onCancel={event => {
    event.preventDefault()
    if (!busy) close()
  }}>
    <button className="icon dismiss" type="button" onClick={close} disabled={busy} aria-label="Закрыть"><X/></button>
    <form onSubmit={save}>
      <h2>{title}</h2>
      {children}
      {error && <div role="alert" className="notice"><AlertCircle size={18}/>{error}</div>}
      <div className="actions">
        <button className="primary" type="submit" disabled={busy}>{busy ? busyText : confirm}</button>
        {!footer && <button type="button" className="quiet" disabled={busy} onClick={close}>Отмена</button>}
      </div>
      {footer}
    </form>
  </dialog>
}

export function Action({ label, title = label, confirm = 'Сохранить', done, onSave, children,
                         className = '', disabled, icon: Icon }) {
  const [show, setShow] = useState(false)
  const { refresh } = usePortal()
  return <>
    <button type="button" disabled={disabled} className={className} onClick={() => setShow(true)}>
      {Icon && <Icon size={18}/>}{label}
    </button>
    {show && <Dialog title={title} confirm={confirm} close={() => setShow(false)} submit={async values => {
      await onSave(values)
      setShow(false)
      refresh(done || 'Изменения сохранены')
    }}>{children}</Dialog>}
  </>
}

export function Message({ text }) {
  return <div className="success" role="status"><Check size={18}/>{text}</div>
}

export function Run({ children, execute, done, className = '' }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const { refresh } = usePortal()
  return <>
    <button className={className} disabled={busy} onClick={async () => {
      setBusy(true)
      setError('')
      try { await execute(); refresh(done) }
      catch (e) { setError(e.message) }
      finally { setBusy(false) }
    }}>{busy ? 'Выполнение…' : children}</button>
    {error && <span className="inline-error" role="alert">{error}</span>}
  </>
}
