import { useState } from 'react'
import { Plus } from 'lucide-react'
import { amount, api, collections, date, kinds, options, post, useLoad, usePortal } from './api'
import { Action, Card, Empty, Field, Heading, LastAction, Load, Run, Status } from './ui'

function amounts(form) {
  const items = Object.entries(form).filter(([k, v]) => k.startsWith('qty-') && v !== '')
    .map(([k, v]) => ({ resourceTypeId: Number(k.slice(4)), quantity: Number(v) }))
  if (!items.length) throw new Error('Укажите количество хотя бы одного ресурса.')
  return items
}

function Quantities({ kind, initial = [], actual = false }) {
  const { types } = usePortal()
  const rows = types.filter(r => actual ? initial.some(i => i.resourceTypeId === r.resourceTypeId)
    : kind === 'station' ? !r.isMeat : kind === 'abattoir' ? r.isMeat : true)
  return <fieldset><legend>{actual ? 'Фактически получено' : 'Состав груза'}</legend>
    {rows.map(t => {
      const row = initial.find(i => i.resourceTypeId === t.resourceTypeId)
      return <Field key={t.resourceTypeId} name={'qty-' + t.resourceTypeId}
        label={t.name + ', ' + t.unit} type="number" step="0.001" min={actual ? 0 : .001} max="999999999.999"
        required={actual} placeholder={actual ? 'План: ' + amount(row.plannedQuantity) : 'Не требуется'}
        defaultValue={actual ? '' : row?.plannedQuantity ?? row?.quantity ?? ''}/>
    })}
  </fieldset>
}

function Cargo({ items = [] }) {
  const { resource } = usePortal()
  return <ul className="cargo">{items.map(row => {
    const t = resource[row.resourceTypeId]
    return <li key={t.resourceTypeId}><span>{t.name}</span>
      <span>{row.actualQuantity != null && 'Получено ' + amount(row.actualQuantity) + ' из '}
        {amount(row.quantity ?? row.plannedQuantity)} {t.unit}</span>
    </li>
  })}</ul>
}

function NewTrip({ request, requests, requestItems }) {
  const { people, warehouses, region } = usePortal()
  const [kind, setKind] = useState(request ? 'district' : 'station')
  const [id, setId] = useState('')
  const order = request || requests.find(r => r.requestId === +id)
  const delivery = kind === 'district'
  const targets = warehouses.filter(w => !w.isCentral && w.districtId === order?.districtId)
  const central = warehouses.find(w => w.isCentral)
  const routes = Object.entries(kinds).filter(([k]) => k !== 'district' || requests?.length)
  const lines = order ? requestItems[order.requestId] : []
  return <Action label={request ? 'Назначить рейс' : 'Новый рейс'} title="Назначить рейс" icon={Plus}
    className="primary" confirm="Назначить" done="Рейс назначен" onSave={v => {
      if (delivery && !central) throw new Error('Не указан центральный склад.')
      return post('/trips', {
        kind, courierId: v.courierId, pickupPoint: delivery ? central.name : v.pickupPoint,
        requestId: delivery ? order.requestId : null, toWarehouseId: delivery ? v.toWarehouseId : null,
        items: delivery ? lines.map(({resourceTypeId, quantity}) => ({ resourceTypeId, quantity })) : amounts(v),
      })
    }}>
    {!request && <Field label="Маршрут" name="kind" value={kind} options={routes} onChange={e => setKind(e.target.value)}/>}
    {delivery ? <>
      {request ? <p>Заявка №{request.requestId} · {region[request.districtId].name}</p> :
        <Field name="requestId" label="Заявка" value={id} onChange={e => setId(e.target.value)}
          options={[['', 'Выберите заявку'], ...options(requests, 'requestId',
            r => '№' + r.requestId + ' · ' + region[r.districtId].name + ' · ' + r.reason)]}/>}
      {order && <>
        <Field key={order.requestId} name="toWarehouseId" label="Склад назначения"
          options={[['', 'Выберите склад района'], ...options(targets, 'warehouseId')]}/>
        <Cargo items={lines}/>
      </>}
    </> : <>
      <Field name="pickupPoint" key={kind} label="Место получения"
        defaultValue={kind === 'station' ? 'Железнодорожная станция' : 'Бойни'}/>
      <Quantities kind={kind}/>
    </>}
    <Field name="courierId" label="Курьер" options={[['', 'Выберите курьера'],
      ...options(people.filter(p => p.role === 'courier'), 'userId', p => p.name + ' · №' + p.userId)]}/>
  </Action>
}

async function itemsFor(rows, path, key) {
  const entries = await Promise.all(rows.map(async r => [r[key], await api(path + '/' + r[key] + '/items')]))
  return Object.fromEntries(entries)
}

export function Supplies() {
  const { role, region, regions, warehouses, types, revision, person } = usePortal()
  const keeper = role === 'storekeeper'
  const query = useLoad(async () => {
    const data = await collections({ requests: '/requests', stock: '/stock' })
    data.items = await itemsFor(data.requests, '/requests', 'requestId')
    return data
  }, [revision])
  return <>
    <Heading title="Снабжение">
      {!keeper && <Action label="Новая заявка" className="primary" icon={Plus} confirm="Подать заявку"
        done="Заявка отправлена" onSave={v => post('/requests', { districtId: v.districtId, reason: v.reason, items: amounts(v) })}>
        <Field label="Район" name="districtId" options={options(regions, 'districtId')}/>
        <Quantities/><Field label="Основание заявки" name="reason" multiline/>
      </Action>}
    </Heading>
    <Load query={query}>{({ requests, stock, items }) => <div className="columns supply">
      <section><h2>Заявки районов</h2>
        {!requests.length && <Empty>Заявок ещё нет.</Empty>}
        {requests.slice().reverse().map(r => <Card key={r.requestId}
          title={region[r.districtId].name} status={<Status value={r.status}/>}
          meta={'Заявка №' + r.requestId + ' · ' + date(r.createdAt)}
          actions={<>
            {role === 'coordinator' && r.status === 'new' && <NewTrip request={r} requestItems={items}/>}
            {keeper && ['new','assigned'].includes(r.status) &&
              <Action label="Отклонить заявку" confirm="Отклонить" done="Заявка отклонена"
                onSave={v => post('/requests/' + r.requestId + '/reject', v)}>
                <Field label="Причина отказа" name="reason" multiline/>
              </Action>}
          </>}>
          <p>{r.reason}</p><Cargo items={items[r.requestId]}/>
          <small>Заявитель: {person[r.requesterId]?.name} №{r.requesterId}</small>
          {r.lastAction?.operation !== 'INSERT' && <LastAction action={r.lastAction}/>}
          {r.rejectionReason && <p>Причина отказа: {r.rejectionReason}</p>}
        </Card>)}
      </section>
      <section><h2>Остатки на складах</h2>
        <div className="table-box"><table className="stock"><thead>
          <tr><th>Склад</th>{types.map(t => <th key={t.resourceTypeId}>{t.name}<br/>{t.unit}</th>)}</tr>
        </thead><tbody>
          {warehouses.map(w => <tr key={w.warehouseId}>
            <th>{w.name}<small>{region[w.districtId].name}</small></th>
            {types.map(t => <td key={t.resourceTypeId}>
              {amount(stock.find(s => s.warehouseId === w.warehouseId && s.resourceTypeId === t.resourceTypeId)?.quantity || 0)}
            </td>)}
          </tr>)}
        </tbody></table></div>
      </section>
    </div>}</Load>
  </>
}

function Receipt({ trip, line, batches, receipts }) {
  const { resource } = usePortal()
  const t = resource[line.resourceTypeId]
  const received = receipts.find(m => m.tripId === trip.tripId && m.resourceTypeId === t.resourceTypeId)
  const parts = batches.filter(b => b.tripId === trip.tripId && b.resourceTypeId === t.resourceTypeId)
  const remainder = +(line.actualQuantity - parts.reduce((sum, b) => sum + b.quantity, 0)).toFixed(3)
  const approved = parts.filter(b => b.inspectionStatus === 'approved').reduce((sum, b) => sum + b.quantity, 0)
  const waiting = parts.some(b => !b.inspectionStatus)
  const count = t.isMeat ? approved : line.actualQuantity
  return <div className="receipt">
    <strong>{t.name}</strong>
    {received ? <p className="permit">На склад принято {amount(received.quantity)} {t.unit}</p> :
      !line.actualQuantity ? <p className="muted">Груз не получен</p> :
      t.isMeat && remainder > 0 ?
        <Action label="Оформить партию" confirm="Зарегистрировать" done="Партия передана врачу на проверку"
          onSave={v => post('/batches', { ...v, tripId: trip.tripId, resourceTypeId: t.resourceTypeId })}>
          <p>Рейс №{trip.tripId} · {trip.pickupPoint}. Осталось распределить: {amount(remainder)} {t.unit}.</p>
          <Field label="Номер партии" name="batchNumber"/>
          <Field label={'Количество, ' + t.unit} name="quantity" type="number" step=".001" min=".001" max={remainder} defaultValue={remainder}/>
        </Action> :
        waiting ? <small>Ожидается заключение врача</small> :
        count === 0 ? <small>Нет допущенных партий</small> :
        <Action label={'Принять ' + amount(count) + ' ' + t.unit} confirm="Принять на склад"
          title="Приёмка на центральный склад" done="Приход зарегистрирован"
          onSave={() => post('/trips/' + trip.tripId + '/resources/' + t.resourceTypeId + '/receive')}>
          <p>{t.name} · {amount(count)} {t.unit} · Рейс №{trip.tripId}</p>
        </Action>}
    {received && <small>Кладовщик №{received.authorId} · {date(received.createdAt)}</small>}
    {!!parts.length && <small>{parts.map(b => b.batchNumber + ': ' + amount(b.quantity) + ' ' + t.unit).join(', ')}</small>}
  </div>
}

function Trip({ trip: t, items, receipts, batches, pending }) {
  const { role, warehouse, person } = usePortal()
  const path = '/trips/' + t.tripId
  const delivery = t.kind === 'district'
  const courier = role === 'courier'
  const keeper = role === 'storekeeper'
  const before = ['planned', 'accepted'].includes(t.status)
  const route = delivery ? t.pickupPoint + ' → ' + warehouse[t.toWarehouseId].name : t.pickupPoint
  return <Card title={route} meta={'Рейс №' + t.tripId + ' · ' + date(t.createdAt)} status={<Status value={t.status}/>}>
    <p className="muted">{kinds[t.kind]}{delivery && ' · Заявка №' + t.requestId}
      {!courier && ' · Курьер: ' + (person[t.courierId]?.name || '№' + t.courierId)}</p>
    <Cargo items={items}/>
    {t.result && <p>{t.result}</p>}
    {keeper && t.status === 'returned' && items.map(line =>
      <Receipt key={line.resourceTypeId} trip={t} line={line} batches={batches} receipts={receipts}/>)}
    {keeper && before && delivery && <details>
      <summary>Состав заявки</summary><Cargo items={pending[t.requestId]}/>
    </details>}
    <div className="actions">
      {courier && t.status === 'planned' &&
        <Run className="primary" execute={() => post(path + '/accept')} done="Рейс принят">Принять рейс</Run>}
      {courier && t.status === 'accepted' && (delivery ? <small>Ожидается выдача груза кладовщиком</small> :
        <Run className="primary" execute={() => post(path + '/depart')} done="Отправление отмечено">Отправиться</Run>)}
      {keeper && delivery && before && <>
        <Action label="Скомплектовать" title="Комплектация груза" done="Груз сохранён"
          onSave={v => api(path + '/items', { items: amounts(v) }, 'PUT')}>
          <p>По заявке №{t.requestId}</p>
          <Cargo items={pending[t.requestId]}/><Quantities initial={items}/>
        </Action>
        {t.status === 'accepted' &&
          <Action label="Передать курьеру" className="primary" title="Выдача груза" confirm="Списать и передать"
            done="Груз выдан курьеру" onSave={() => post(path + '/dispatch')}>
            <p>{route}</p><Cargo items={items}/>
          </Action>}
      </>}
      {courier && t.status === 'in_transit' && <>
        <Action label={delivery ? 'Подтвердить доставку' : 'Завершить рейс'} className="primary"
          confirm={delivery ? 'Передача подтверждена' : 'Подтвердить возвращение'}
          onSave={v => post(path + '/finish', { confirmation: v.confirmation, items: delivery ? [] : amounts(v) })}
          done={delivery ? 'Груз зачислен на склад района' : 'Рейс завершён. Груз доступен для приёмки'}>
          <p>{route}</p>
          {delivery ? <Cargo items={items}/> : <Quantities actual initial={items}/>}
          <Field label={delivery ? 'Подтверждение передачи' : 'Результат рейса'} name="confirmation" multiline/>
        </Action>
        <Action label="Груз утрачен" title="Сообщить об утрате груза" className="quiet" confirm="Подтвердить утрату"
          done="Утрата зарегистрирована" onSave={v => post(path + '/lost', v)}>
          <Field label="Обстоятельства утраты" name="reason" multiline/>
        </Action>
      </>}
      {!keeper && before && <Action label={courier ? 'Отказаться' : 'Отменить рейс'} className="quiet" title="Отмена рейса"
        confirm="Отменить рейс" onSave={v => post(path + '/cancel', v)} done="Рейс отменён">
        <Field label="Причина отмены" name="reason" multiline/>
      </Action>}
    </div>
    {t.lastAction ? <LastAction action={t.lastAction}/> : <small>Координатор №{t.coordinatorId} · {date(t.updatedAt)}</small>}
  </Card>
}

export function Trips() {
  const { role, revision } = usePortal()
  const keeper = role === 'storekeeper'
  const query = useLoad(async () => {
    const data = await collections({ trips: '/trips', requests: role === 'coordinator' && '/requests',
      receipts: keeper && '/receipts', batches: keeper && '/batches' })
    data.requests = data.requests.filter(r => r.status === 'new')
    const needed = keeper ? data.trips.filter(t => t.kind === 'district' && ['planned', 'accepted'].includes(t.status)) : data.requests
    const [cargo, pending] = await Promise.all([itemsFor(data.trips, '/trips', 'tripId'),
      itemsFor(needed, '/requests', 'requestId')])
    return { ...data, cargo, pending }
  }, [revision])
  return <Load query={query}>{({ trips, requests, cargo, pending, receipts, batches }) => <>
    <Heading title={role === 'courier' ? 'Мои рейсы' : 'Рейсы курьеров'}>
      {role === 'coordinator' && <NewTrip key={requests.map(r => r.requestId).join()} requests={requests} requestItems={pending}/>}
    </Heading>
    {!trips.length && <Empty>Рейсов пока нет.</Empty>}
    <div className="grid">
      {trips.slice().sort((a, b) => b.tripId - a.tripId).map(t =>
        <Trip key={t.tripId} trip={t} items={cargo[t.tripId]} {...{ receipts, batches, pending }}/>)}
    </div>
  </>}</Load>
}

export function Batches() {
  const { role, resource, revision, person } = usePortal()
  const query = useLoad(() => api('/batches'), [revision])
  return <>
    <Heading title="Партии мяса"/>
    <Load query={query}>{rows => rows.length ? <div className="grid">
      {rows.map(b => <Card key={b.batchId} title={b.batchNumber} meta={'Рейс №' + b.tripId}
        status={<Status value={b.inspectionStatus || 'pending'}/>}>
        <p>{resource[b.resourceTypeId].name} · {amount(b.quantity)} {resource[b.resourceTypeId].unit}</p>
        {b.conclusion ? <>
          <p>{b.conclusion}</p>
          {!b.lastAction && <small>{person[b.inspectedBy]?.name || 'Врач №' + b.inspectedBy} · {date(b.updatedAt)}</small>}
        </> : role === 'doctor' &&
          <Action label="Проверить партию" className="primary" title={'Партия ' + b.batchNumber}
            onSave={v => post('/batches/' + b.batchId + '/inspect', v)} done="Заключение врача записано"
            confirm="Сохранить заключение">
            <Field label="Решение врача" name="inspectionStatus"
              options={[['', 'Выберите решение'], ['approved', 'Допустить'], ['rejected', 'Отклонить']]}/>
            <Field label="Заключение" name="conclusion" multiline/>
          </Action>}
        <LastAction action={b.lastAction}/>
      </Card>)}
    </div> : <Empty>Кладовщик ещё не зарегистрировал ни одной партии.</Empty>}</Load>
  </>
}
