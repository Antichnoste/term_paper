import { CalendarPlus, Check, LockKeyhole, Mail, MailOpen } from 'lucide-react'
import { api, post, useLoad, usePortal, date, options, userLabel, health } from './api'
import { Action, Card, Empty, Field, Heading, Load, Run, Status } from './ui'

function TimeField({ value }) {
  const local = d => new Date(+d - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
  return <Field name="scheduledAt" label="Дата и время приёма" type="datetime-local"
    defaultValue={value && local(new Date(value))} min={local(new Date())}/>
}

function Visit({ visit, doctor }) {
  const { person } = usePortal()
  const v = visit
  const path = '/medical/visits/' + v.visitId
  const editable = doctor && v.status === 'scheduled'
  const title = doctor ? person[v.patientId]?.name || 'Пациент №' + v.patientId : 'Приём у врача №' + v.doctorId
  return <Card title={title} meta={date(v.scheduledAt) + ' · №' + v.visitId}
    status={<Status value={v.status}>{{completed: 'Завершён', cancelled: 'Отменён'}[v.status]}</Status>}
    actions={editable && <>
      <Action className="primary" label="Провести осмотр" confirm="Опубликовать результат"
        done="Результат опубликован" onSave={data => post(path + '/complete', data)}>
        <p>{title} · {date(v.scheduledAt)}</p>
        <Field name="symptoms" label="Симптомы" multiline required={false} placeholder="Если симптомов нет, оставьте поле пустым"/>
        <Field name="healthState" label="Состояние" options={[['', 'Выберите состояние'], ...Object.entries(health)]}/>
        <Field name="prescription" label="Назначение" multiline/>
      </Action>
      <Action label="Перенести" title="Перенести приём" confirm="Перенести" done="Приём перенесён"
        onSave={data => api(path, { scheduledAt: new Date(data.scheduledAt).toISOString() }, 'PATCH')}>
        <p>{title} · {date(v.scheduledAt)}</p><TimeField value={v.scheduledAt}/>
      </Action>
      <Action label="Отменить приём" className="quiet" title="Отменить приём?" confirm="Да, отменить"
        onSave={() => post(path + '/cancel')} done="Приём отменён">
        <p>{title} · {date(v.scheduledAt)}</p>
      </Action>
    </>}>
    <small>{doctor && 'Врач №' + v.doctorId + ' · '}Изменено {date(v.updatedAt)}</small>
    {v.status === 'completed' && <dl className="facts">
      <dt>Осмотр</dt><dd>{date(v.examinedAt)}</dd>
      <dt>Состояние</dt><dd>{health[v.healthState]}</dd>
      <dt>Симптомы</dt><dd>{v.symptoms || 'Нет'}</dd>
      <dt>Назначение</dt><dd>{v.prescription}</dd>
    </dl>}
  </Card>
}

export function Visits() {
  const { people, revision } = usePortal()
  const query = useLoad(() => api('/medical/visits'), [revision])
  return <>
    <Heading title="Приёмы врача">
      <Action icon={CalendarPlus} label="Назначить приём" className="primary" confirm="Назначить"
        done="Пациенту отправлено уведомление" onSave={v => post('/medical/visits',
          { ...v, scheduledAt: new Date(v.scheduledAt).toISOString() })}>
        <Field label="Пациент" name="patientId" options={[['', 'Выберите пациента'], ...options(people, 'userId', userLabel)]}/>
        <TimeField/>
      </Action>
    </Heading>
    <Load query={query}>{rows => <div className="columns">
      <section><h2>Ближайшие приёмы</h2>
        {!rows.some(v => v.status === 'scheduled') && <Empty>Нет назначенных приёмов.</Empty>}
        {rows.filter(v => v.status === 'scheduled').map(v => <Visit key={v.visitId} doctor visit={v}/>)}
      </section>
      <section><h2>История приёмов</h2>
        {!rows.some(v => v.status !== 'scheduled') && <Empty>Завершённых и отменённых приёмов пока нет.</Empty>}
        {rows.filter(v => v.status !== 'scheduled').reverse().map(v => <Visit key={v.visitId} doctor visit={v}/>)}
      </section>
    </div>}</Load>
  </>
}

export function Personal() {
  const { user, region, notifications, revision, go } = usePortal()
  const query = useLoad(() => api('/me/visits'), [revision])
  const mine = region[user.districtId]
  return <>
    <Heading title="Личный кабинет"/>
    <section className="residence">
      <div><p className="eyebrow">Мой район</p><h2>{mine.name}</h2></div>
      <div>{mine.quarantine ? <><div className="alert-level danger"><LockKeyhole size={17}/>Карантин</div>
        <p>{mine.restrictions}</p></> : <p>Действующих ограничений нет.</p>}
        {user.exitAllowed && <p className="permit"><Check size={17}/>Выход разрешён: {user.permissionReason}</p>}
      </div>
      <button onClick={() => go('map')}>На карте</button>
    </section>
    <div className="columns">
      <section><h2>Мои приёмы</h2>
        <Load query={query}>{rows => rows.length ? rows.map(v => <Visit key={v.visitId} visit={v}/>) :
          <Empty>Врач ещё не назначал вам приёмов.</Empty>}</Load>
      </section>
      <section><h2>Уведомления</h2>
        {!notifications.length && <Empty>Новых сообщений нет.</Empty>}
        {notifications.map(n => {
          const Icon = n.readAt ? MailOpen : Mail
          const visit = query.data?.find(v => v.visitId === n.visitId)
          return <div className={'letter' + (n.readAt ? '' : ' unread')} key={n.notificationId}>
            <Icon size={20}/><div>
              <p>{n.message}</p><small>{date(n.createdAt)}{visit && ' · Приём №' + visit.visitId}</small>
              {!n.readAt && <Run className="link" execute={() => post('/me/notifications/' + n.notificationId + '/read')}>Отметить прочитанным</Run>}
            </div>
          </div>
        })}
      </section>
    </div>
  </>
}
