import { Plus } from 'lucide-react'
import { api, collections, date, options, post, results, useLoad, usePortal, userLabel } from './api'
import { Action, Card, Empty, Field, Heading, Load, Run, Status } from './ui'

export function RequestExpedition({ district }) {
  const { regions } = usePortal()
  return <Action label="Запросить экспедицию" confirm="Отправить запрос" done="Запрос передан координатору"
    onSave={v => post('/expeditions/request', { ...v, districtId: district?.districtId ?? v.districtId })}>
    {district ? <p>{district.name}</p> :
      <Field label="Район" name="districtId" options={[['', 'Выберите район'], ...options(regions, 'districtId')]}/>}
    <Field label="Цель экспедиции" name="goal" multiline placeholder="Что нужно выяснить в районе?"/>
  </Action>
}

function Responsible() {
  const { people } = usePortal()
  return <Field label="Ответственный" name="responsibleId"
    options={[['', 'Выберите ответственного'], ...options(people, 'userId', userLabel)]}/>
}

function Mission({ mission, samples, experiments }) {
  const { person, user, region, role } = usePortal()
  const e = mission
  const path = '/expeditions/' + e.expeditionId
  const owner = e.coordinatorId === user.userId
  return <Card title={e.goal} meta={region[e.districtId].name + ' · Экспедиция №' + e.expeditionId}
    status={<Status value={e.status}/>}>
    {e.requesterId && <p>Запросил: {person[e.requesterId]?.name} №{e.requesterId}</p>}
    {e.responsibleId && <p className="muted">Ответственный: {person[e.responsibleId]?.name || '№' + e.responsibleId}</p>}
    {role === 'coordinator' && e.status === 'requested' && <div className="actions">
      <Action className="primary" label="Назначить ответственного" confirm="Запланировать"
        done="Экспедиция запланирована" onSave={data => post(path + '/plan', data)}>
        <p>{region[e.districtId].name} · {e.goal}</p>
        <Responsible/>
      </Action>
      <Action label="Отклонить" title="Отклонить запрос?" confirm="Отклонить"
        done="Запрос отклонён" onSave={() => post(path + '/reject')}><p>{e.goal}</p></Action>
    </div>}
    {owner && e.status === 'planned' && <div className="actions">
      <Run className="primary" done="Экспедиция отправлена" execute={() => post(path + '/start')}>Отправить</Run>
      <Action className="quiet" label="Отменить" title="Отменить экспедицию?" confirm="Да, отменить"
        onSave={() => post(path + '/cancel')}><p>{e.goal}</p></Action>
    </div>}
    {owner && e.status === 'in_progress' &&
      <Action label="Завершить экспедицию" className="primary" confirm="Завершить" done="Отчёт экспедиции сохранён"
        onSave={({ report, labels }) => post(path + '/complete', {
          report, labels: labels.split('\n').map(s => s.trim()).filter(Boolean),
        })}>
        <p>{e.goal}</p>
        <Field name="report" label="Отчёт" multiline/>
        <Field name="labels" label="Метки образцов, по одной на строку" multiline required={false}
          placeholder="Оставьте пустым, если образцов нет"/>
      </Action>}
    {e.report && <><p>{e.report}</p>
      {!samples.length && <small>Без образцов</small>}
      {samples.map(s => {
        const used = experiments.some(x => x.sampleId === s.sampleId)
        return <div key={s.sampleId} className="line">
          <span>{s.label}</span>
          {role === 'doctor' && (used ? <small>Использован</small> :
            <Action label="Начать эксперимент" title={'Образец: ' + s.label} confirm="Начать"
              done="Эксперимент начат" onSave={v => post('/experiments', { ...v, sampleId: s.sampleId })}>
              <Field name="goal" label="Цель эксперимента" multiline/>
            </Action>)}
        </div>
      })}
    </>}
    <small>{e.coordinatorId && person[e.coordinatorId]?.name + ' №' + e.coordinatorId + ' · '}{date(e.updatedAt)}</small>
  </Card>
}

export function Research() {
  const { revision, role, regions, user, person } = usePortal()
  const doctor = role === 'doctor'
  const query = useLoad(async () => {
    const data = await collections({ missions: '/expeditions', experiments: doctor && '/experiments' })
    const samples = await Promise.all(data.missions.filter(m => m.status === 'completed')
      .map(m => api('/expeditions/' + m.expeditionId + '/samples')))
    return { ...data, samples: samples.flat() }
  }, [revision])
  return <>
    <Heading title={doctor ? 'Исследования' : 'Экспедиции'}>
      {doctor ? <RequestExpedition/> : <Action label="Новая экспедиция" icon={Plus} className="primary" confirm="Запланировать"
        onSave={data => post('/expeditions', data)} done="Экспедиция запланирована">
        <Field label="Район" name="districtId" options={options(regions, 'districtId')}/>
        <Responsible/>
        <Field label="Цель экспедиции" name="goal" multiline/>
      </Action>}
    </Heading>
    <Load query={query}>{({ missions, samples, experiments }) => <div className={doctor ? 'columns' : 'grid'}>
      {doctor && <section><h2>Эксперименты</h2>
        {!experiments.length && <Empty>Выберите свободный образец в завершённой экспедиции.</Empty>}
        {experiments.slice().reverse().map(e => {
          const s = samples.find(item => item.sampleId === e.sampleId)
          return <Card key={e.experimentId} title={e.goal} meta={s?.label + ' · Экспедиция №' + s?.expeditionId}
            status={<Status value={e.result ? 'completed' : 'in_progress'}/>}>
            {e.result ? <><p>{results[e.result]}</p><p>{e.conclusion}</p></> :
              e.doctorId === user.userId && <Action label="Завершить эксперимент" confirm="Записать результат"
                done="Результат сохранён" onSave={v => post('/experiments/' + e.experimentId + '/complete', v)}>
                <Field name="result" label="Результат" options={[['', 'Выберите результат'], ...Object.entries(results)]}/>
                <Field name="conclusion" label="Вывод" multiline/>
              </Action>}
            <small>{person[e.doctorId]?.name} №{e.doctorId} · {date(e.updatedAt)}</small>
          </Card>
        })}
      </section>}
      <section className={doctor ? '' : 'contents'}>
        {doctor && <h2>Экспедиции и образцы</h2>}
        {!missions.length && <Empty>Экспедиций ещё нет.</Empty>}
        {missions.slice().reverse().map(m => <Mission key={m.expeditionId} mission={m} experiments={experiments}
          samples={samples.filter(s => s.expeditionId === m.expeditionId)}/>)}
      </section>
    </div>}</Load>
  </>
}
