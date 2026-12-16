import { useState } from 'react'
import { House, LockKeyhole, ShieldCheck } from 'lucide-react'
import { usePortal } from './api'
import { areas } from './areas'

export function Town() {
  const { regions, user } = usePortal()
  const [picked, pick] = useState()
  const [hover, setHover] = useState()
  const current = regions.find(r => r.districtId === (picked ?? user?.districtId)) ||
    regions.find(r => r.quarantine) || regions[0]
  if (!current) return <p className="empty">Сведения о районах пока недоступны.</p>
  const photo = areas[current.name]?.photo
  const locked = current.quarantine
  const StateIcon = locked ? LockKeyhole : ShieldCheck
  return <>
    <div className="map-title">
      <div><p className="eyebrow">Карта карантина</p><h1>Город-на-Горхоне</h1></div>
      <div className="legend">
        <span><i className="swatch red"/>Карантин</span>
        <span><i className="swatch"/>Без карантина</span>
      </div>
    </div>
    <div className="atlas">
      <div className="map-frame">
        <svg className="town" viewBox="310 0 1940 1178" preserveAspectRatio="xMidYMid slice"
          aria-label="Карта районов города" role="img">
          <defs>
            <pattern id="cordon" width="17" height="17" patternUnits="userSpaceOnUse" patternTransform="rotate(35)">
              <rect width="17" height="17" fill="#a3241d" fillOpacity=".42"/>
              <path d="M1 0V17" stroke="#791612" strokeOpacity=".64" strokeWidth="4"/>
            </pattern>
          </defs>
          <image href="/art/town.png" width="2560" height="1178"/>
          {regions.map(row => {
            const area = areas[row.name]
            if (!area) return null
            const { x, y, labelX = x, points } = area
            const hot = (hover ?? current.districtId) === row.districtId
            const width = row.name.length * 19 + 34
            return <g key={row.districtId} className={'zone' + (hot ? ' hot' : '') + (row.quarantine ? ' locked' : '')}
                onClick={() => pick(row.districtId)} onMouseEnter={() => setHover(row.districtId)} onMouseLeave={() => setHover(null)}>
              <title>{row.name}: {row.quarantine ? 'карантин' : 'без карантина'}</title>
              <polygon points={points} className="boundary"/>
              <g transform={'translate(' + x + ' ' + (y - 23) + ')'}>
                <circle r={row.quarantine ? 29 : 14} className="pin"/>
                {row.quarantine && <LockKeyhole x="-15" y="-15" size={30} color="#fff4d9"/>}
              </g>
              <g transform={'translate(' + labelX + ' ' + (y + 40) + ')'} className="label">
                <rect x={-width / 2} y="-26" width={width} height="52" className="tag"/>
                <text y="11" textAnchor="middle">{row.name}</text>
              </g>
            </g>
          })}
        </svg>
        <div className="compass" aria-hidden="true"><span>С</span><svg viewBox="-50 -50 100 100">
          <circle r="33"/><circle r="29" strokeDasharray="1 3"/>
          <path d="M-46 0H46 M0 -46V46 M-24 -24L24 24M-24 24L24 -24"/>
          <path fill="currentColor" d="M0 -48L7 0 0 -7 -7 0ZM0 48L7 0 0 7 -7 0Z"/>
          <path fill="currentColor" d="M-41 0L0 -5 41 0 0 5Z"/>
        </svg></div>
      </div>
      <aside className="gazette">
        <section className="district-info" aria-live="polite">
          <div className="district-picture" style={{ backgroundImage: photo && `url(/art/districts/${photo})` }}>
            <h2>{current.name}</h2>
          </div>
          <div className="district-copy">
            <div className={'alert-level ' + (locked ? 'danger' : '')}>
              <StateIcon size={20}/>{locked ? 'Карантин' : 'Без карантина'}
            </div>
            <p>{locked ? current.restrictions : 'Действующих ограничений нет.'}</p>
          </div>
        </section>
        <div className="region-list">
          <h3 className="eyebrow">Районы города · {regions.length}</h3>
          <div className="districts">
            {regions.map(row => <button key={row.districtId} aria-pressed={current === row} aria-label={row.name}
              title={row.quarantine ? 'Карантин' : 'Без карантина'}
              onMouseEnter={() => setHover(row.districtId)} onMouseLeave={() => setHover(null)}
              onClick={() => pick(row.districtId)}>
              <i className={'swatch' + (row.quarantine ? ' red' : '')}/>{row.name}
              {user?.districtId === row.districtId && <House size={14} aria-label="Мой район"/>}
            </button>)}
          </div>
        </div>
      </aside>
    </div>
  </>
}
