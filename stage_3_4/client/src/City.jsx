import { useState } from 'react'
import { FilePlus2, Plus } from 'lucide-react'
import { api, post, collections, useLoad, usePortal, date, options, userLabel, states, operations, roles } from './api'
import { Action, Card, Empty, Field, Heading, LastAction, Load, Status } from './ui'
import { RequestExpedition } from './Research'

const recommendation = { quarantine: 'Ввести или сохранить карантин', clear: 'Без карантина' }
const orders = { create: 'Ввести карантин', change: 'Изменить приказ', close: 'Снять карантин' }
const history = { create: 'Введён карантин', change: 'Изменены ограничения', close: 'Карантин снят' }

function DistrictOrders({ district, assessments, versions, missions }) {
  const { role, person } = usePortal()
  const latest = assessments[0]
  const report = missions.find(m => m.status === 'completed')
  const pending = missions.find(m => ['requested', 'planned', 'in_progress'].includes(m.status))
  const active = district.quarantine
  const used = latest && versions.some(v => v.assessmentId === latest.assessmentId)
  const action = latest?.recommendation === 'quarantine' ? (active ? 'change' : 'create') : (active ? 'close' : null)
  return <Card title={district.name} status={<Status value={active ? 'danger' : 'normal'}>{active ? 'Карантин' : 'Без карантина'}</Status>}>
    {active && <p className="emphasis">{district.restrictions}</p>}
    {latest ? <div className="assessment">
      <small>{person[latest.doctorId]?.name} · {date(latest.createdAt)}</small>
      <p>{states[latest.state]}. {recommendation[latest.recommendation]}.</p>
      <p className="muted">{latest.reason}</p>
    </div> : <p className="muted">У района пока нет оценки врача.</p>}
    {pending && <p>Экспедиция №{pending.expeditionId} · <Status value={pending.status}/></p>}
    {report && <details>
      <summary>Последний отчёт · Экспедиция №{report.expeditionId}</summary>
      <div className="entry"><strong>{report.goal}</strong><p>{report.report}</p><small>{date(report.updatedAt)}</small></div>
    </details>}
    <div className="actions">
      {role === 'doctor' ? <Action label="Оценить район" title={'Оценка: ' + district.name} icon={FilePlus2}
        confirm="Сохранить оценку" done="Рекомендация передана координатору"
        onSave={v => post('/quarantine/assessments', { ...v, districtId: district.districtId })}>
        {report && <div className="assessment"><small>Последний отчёт · №{report.expeditionId} · {date(report.updatedAt)}</small>
          <strong>{report.goal}</strong><p>{report.report}</p></div>}
        <Field name="state" label="Состояние района" options={[['', 'Выберите состояние'], ...Object.entries(states)]}/>
        <Field name="recommendation" label="Рекомендация" options={[['', 'Выберите рекомендацию'], ...Object.entries(recommendation)]}/>
        <Field name="reason" label="Основание оценки" multiline/>
      </Action> : latest && !used && action ? <Action label={orders[action]} confirm={orders[action]} className="primary"
        done="Приказ сохранён. Жители уведомлены" onSave={v => post('/quarantine/orders', {
          districtId: district.districtId, assessmentId: latest.assessmentId, action,
          restrictions: action === 'close' ? 'Ограничения сняты' : v.restrictions, reason: v.reason,
        })}>
        <p>{district.name} · {recommendation[latest.recommendation]}</p>
        <p className="muted">{latest.reason}</p>
        {action !== 'close' && <Field label="Ограничения для жителей" name="restrictions" multiline defaultValue={district.restrictions || ''}/>}
        <Field label="Основание приказа" name="reason" multiline/>
      </Action> : used && <small>Для следующего приказа нужна новая оценка.</small>}
      {role === 'doctor' && <RequestExpedition district={district}/>}
    </div>
    {!!versions.length && <details>
      <summary>История приказов · {versions.length}</summary>
      {versions.map(v => <div className="entry" key={v.versionId}>
        <strong>№{v.orderId}, версия {v.number}. {history[v.action]}</strong>
        <p>{v.restrictions}</p><p className="muted">{v.reason}</p>
        <small>{person[v.authorId]?.name} · {date(v.createdAt)}</small>
      </div>)}
    </details>}
    {assessments.length > 1 && <details>
      <summary>Предыдущие оценки · {assessments.length - 1}</summary>
      {assessments.slice(1).map(a => <div className="entry" key={a.assessmentId}>
        <strong>{states[a.state]}. {recommendation[a.recommendation]}</strong>
        <p>{a.reason}</p><small>{person[a.doctorId]?.name} · {date(a.createdAt)}</small>
      </div>)}
    </details>}
  </Card>
}

export function Quarantine() {
  const { regions, revision, role } = usePortal()
  const query = useLoad(async () => {
    const { assessments, orders, missions } = await collections({
      assessments: '/quarantine/assessments', orders: '/quarantine/orders', missions: role === 'doctor' && '/expeditions',
    })
    const versions = await Promise.all(orders.map(async o => {
      const rows = await api('/quarantine/orders/' + o.orderId + '/versions')
      return rows.map(v => ({ ...v, districtId: o.districtId }))
    }))
    assessments.sort((a, b) => b.createdAt.localeCompare(a.createdAt) || b.assessmentId - a.assessmentId)
    missions.sort((a, b) => b.updatedAt.localeCompare(a.updatedAt))
    return { assessments, missions, versions: versions.reverse().flat() }
  }, [revision])
  return <>
    <Heading title="Карантинные приказы"/>
    <Load query={query}>{({ assessments, versions, missions }) => <div className="grid">
      {[...regions].sort((a, b) => b.quarantine - a.quarantine).map(d => <DistrictOrders key={d.districtId} district={d}
        assessments={assessments.filter(a => a.districtId === d.districtId)}
        missions={missions.filter(m => m.districtId === d.districtId)}
        versions={versions.filter(v => v.districtId === d.districtId)}/>)}
    </div>}</Load>
  </>
}

function Permissions() {
  const { people, person, region } = usePortal()
  const [id, setId] = useState('')
  const resident = person[id]
  const district = resident && region[resident.districtId]
  return <section><h2>Разрешение на выход</h2>
    <div className="record">
      <Field label="Житель" name="residentId" value={id} onChange={e => setId(e.target.value)}
        options={[['', 'Выберите жителя'], ...options(people, 'userId', userLabel)]}/>
      {resident && <>
        <p>{district.name} · {district.quarantine ? 'Карантин' : 'Без карантина'}</p>
        <p>{resident.exitAllowed ? 'Выход разрешён: ' + resident.permissionReason :
          district.quarantine ? 'Разрешение не выдано.' : 'Разрешение не требуется.'}</p>
        <LastAction action={resident.permissionAction}/>
        {resident.exitAllowed ?
          <Action label="Отозвать разрешение" confirm="Отозвать" done="Разрешение отозвано"
            onSave={() => api('/residents/' + id + '/exit-permission', { allowed: false, districtId: resident.districtId }, 'PUT')}>
            <p>{resident.name} · {district.name}</p>
          </Action> : district.quarantine &&
          <Action label="Выдать разрешение" confirm="Разрешить выход" done="Выход разрешён"
            onSave={v => api('/residents/' + id + '/exit-permission', { allowed: true, reason: v.reason, districtId: resident.districtId }, 'PUT')}>
            <p>{resident.name} · {district.name}</p>
            <Field label="Основание разрешения" name="reason" multiline/>
          </Action>}
      </>}
    </div>
  </section>
}

function NewMove({ rows }) {
  const { people, person, regions } = usePortal()
  const [id, choose] = useState('')
  const free = people.filter(p => !rows.some(r => r.residentId === p.userId && r.status === 'planned'))
  return <Action label="Оформить переселение" confirm="Оформить" icon={Plus} className="primary"
    done="Переселение запланировано" onSave={v => post('/relocations', v)}>
    <Field name="residentId" label="Житель" value={id} onChange={e => choose(e.target.value)}
      options={[['', 'Выберите жителя'], ...options(free, 'userId', userLabel)]}/>
    <Field name="toDistrictId" label="Район назначения"
      options={[['', 'Выберите район'], ...options(regions.filter(r => r.districtId !== person[id]?.districtId), 'districtId',
        r => r.name + (r.quarantine ? ' · карантин' : ''))]}/>
    <Field name="reason" label="Основание переселения" multiline/>
  </Action>
}

export function Relocations() {
  const { user, person, region, revision } = usePortal()
  const query = useLoad(() => api('/relocations'), [revision])
  return <Load query={query}>{rows => <>
    <Heading title="Переселение"><NewMove key={rows.length} rows={rows}/></Heading>
    <div className="columns">
      <section><h2>Заявки на переселение</h2>
        {!rows.length && <Empty>Заявок пока нет.</Empty>}
        {rows.slice().reverse().map(r => {
          const editable = r.status === 'planned' && r.coordinatorId === user.userId
          const route = region[r.fromDistrictId].name + ' → ' + region[r.toDistrictId].name
          const path = '/relocations/' + r.relocationId
          return <Card key={r.relocationId} title={person[r.residentId]?.name || 'Житель №' + r.residentId}
            meta={'№' + r.relocationId + ' · ' + date(r.updatedAt)} status={<Status value={r.status}/>}
            actions={editable && <>
              <Action className="primary" label="Подтвердить переезд" confirm="Подтвердить" done="Район жителя изменён"
                onSave={() => post(path + '/complete')}>
                <p>{person[r.residentId]?.name} · {route}</p>
                <p className="muted">После переезда разрешение на выход сбросится.</p>
              </Action>
              <Action label="Отменить" title="Отменить переселение" confirm="Отменить заявку"
                onSave={v => post(path + '/cancel', v)}>
                <Field label="Причина отмены" name="reason" multiline/>
              </Action>
            </>}>
            <p>{route}</p><p className="muted">{r.reason}</p>
            <small>Оформил: {person[r.coordinatorId]?.name} №{r.coordinatorId}</small>
            {r.resultReason && <p>Причина отмены: {r.resultReason}</p>}
            {editable && region[r.fromDistrictId].quarantine &&
              <p>{person[r.residentId]?.exitAllowed ? 'Выход разрешён' : 'Необходимо разрешение на выход.'}</p>}
          </Card>
        })}
      </section>
      <Permissions/>
    </div>
  </>}</Load>
}

export function Roles() {
  const { people, region } = usePortal()
  return <>
    <Heading title="Роли пользователей"/>
    <div className="grid">
      {people.map(p => <Card key={p.userId} title={p.name} meta={p.login + ' · №' + p.userId}
        status={<Status value="role">{roles[p.role]}</Status>}>
        <p>{region[p.districtId].name}</p>
        {p.role !== 'admin' && <Action label="Изменить роль" title={'Роль: ' + p.login}
          confirm="Назначить" done="Роль изменена" onSave={v => api('/users/' + p.userId + '/role', v, 'PUT')}>
          <p>{p.name} · {roles[p.role]}</p>
          <Field label="Новая роль" name="role" options={[['', 'Выберите роль'],
            ...Object.entries(roles).filter(([role]) => role !== 'admin' && role !== p.role)]}/>
          <p className="muted">После смены роли пользователю нужно войти заново.</p>
        </Action>}
      </Card>)}
    </div>
  </>
}

const objectNames = {
  assessment: 'Оценка района', app_user: 'Учётная запись', order_version: 'Версия приказа',
  resource_request: 'Заявка на ресурсы', courier_trip: 'Рейс', expedition: 'Экспедиция',
  experiment: 'Эксперимент', stock_movement: 'Движение запаса', medical_visit: 'Приём',
  meat_batch: 'Партия мяса', relocation: 'Переселение', notification: 'Уведомление',
}

export function Audit() {
  const { person, revision } = usePortal()
  const query = useLoad(() => api('/audit'), [revision])
  return <>
    <Heading title="Журнал действий"/>
    <Load query={query}>{rows => rows.length ? <div className="table-box"><table>
      <thead><tr><th>Время</th><th>Автор</th><th>Запись</th><th>Действие</th></tr></thead>
      <tbody>{rows.map(e => <tr key={e.logId}>
        <td>{date(e.createdAt)}</td><td>{person[e.userId]?.name} · №{e.userId}</td>
        <td>{objectNames[e.tableName] || e.tableName} №{e.recordKey}</td>
        <td>{operations[e.operation] || e.operation}</td>
      </tr>)}</tbody>
    </table></div> : <Empty>Записей пока нет.</Empty>}</Load>
  </>
}
