import {useState,useEffect} from 'react'
import {api,date,dayKey,time,money,Movie,Ticket,Catalog,Show} from './api'

type Props={movie:Movie; city:string; catalog:Catalog; remember:(name:string)=>void; history:()=>void}
export function Booking({movie,city,catalog,remember,history}:Props){
  const {shows,theatres}=catalog
  const halls=theatres.filter(t=>t.city===city)
  const options=shows.filter(s=>s.movieId===movie.id && Date.parse(s.startsAt)>Date.now() && halls.some(t=>t.id===s.theatreId)).sort((a,b)=>Date.parse(a.startsAt)-Date.parse(b.startsAt))
  const days=[...new Set(options.map(s=>dayKey(s.startsAt)))]
  const [day,pickDay]=useState(days[0]),[show,pick]=useState<Show>()
  const [ticket,confirm]=useState<Ticket>()
  if(ticket) return <><div className="kicker">BOOKING CONFIRMED</div><Receipt catalog={catalog} ticket={ticket}/><button className="primary" onClick={history}>View my tickets</button></>
  return <>
    <h2>{movie.title}</h2><p>{city} · {movie.language} · Showtimes in IST</p>
    {!options.length?<p>No upcoming shows in {city}. Choose another city or schedule a show in Manage.</p>:show?
      <SeatPicker key={show.id} show={show} hall={halls.find(t=>t.id===show.theatreId)!} back={()=>pick(undefined)} done={t=>{remember(t.customer);confirm(t)}}/>:
      <><div className="row">{days.map(d=><button key={d} className={d===day?'active':''} onClick={()=>pickDay(d)}>{date(d+'T12:00:00Z')}</button>)}</div>
      {halls.map(h=>{
        const times=options.filter(s=>s.theatreId===h.id&&dayKey(s.startsAt)===day)
        return times.length?<section key={h.id}><h3>{h.name}</h3><div className="row">{times.map(s=><button key={s.id} className="showtime" onClick={()=>pick(s)}>{time(s.startsAt)} · {money(s.price)}</button>)}</div></section>:null
      })}</>}
  </>
}
function SeatPicker({show,hall,back,done}:{show:Show;hall:Catalog['theatres'][number];back:()=>void;done:(t:Ticket)=>void}){
  const [free,available]=useState<number[]>(),[chosen,choose]=useState<number[]>([])
  const [error,warn]=useState(''),[busy,wait]=useState(false)
  async function reload(){
    try {available(await api<number[]>('shows/'+show.id+'/seats'))} catch(e){warn((e as Error).message)}
  }
  useEffect(()=>{void reload()},[])
  return <form onSubmit={async e=>{
    e.preventDefault()
    const customer=String(new FormData(e.currentTarget).get('customer')).trim()
    if(!customer) return warn('Enter your booking name.')
    wait(true)
    try{done(await api<Ticket>('bookings','POST',{showId:show.id,seats:chosen,customer}))}
    catch(e){warn((e as Error).message);choose([]);await reload()}
    finally{wait(false)}
  }}>
    <button type="button" disabled={busy} onClick={back}>← Change show</button>
    <p>{hall.name} · {date(show.startsAt)} · {time(show.startsAt)}</p>
    <div className="screen">SCREEN</div>
    {!free? !error&&'Loading seats…':free.length===0?'Sold out':<div className="seats">{Array.from({length:hall.capacity},(_,i)=>i+1).map(n=>{
      const selected=chosen.includes(n)
      return <button type="button" key={n} aria-label={'Seat '+n} aria-pressed={selected} disabled={busy||!free.includes(n)||(!selected&&chosen.length>=20)} className={selected?'active':''} onClick={()=>choose(selected?chosen.filter(s=>s!==n):[...chosen,n])}>{n}</button>
    })}</div>}
    <p className="legend">Outlined · Available　 <b>Coral · Selected</b>　 Grey · Taken</p>
    <input name="customer" required maxLength={80} placeholder="Booking name" aria-label="Booking name"/>
    <p>{chosen.length? 'Seats '+chosen.join(', '):'Select up to 20 seats'} · {money(show.price)} each</p>
    {error&&<p role="alert">{error}</p>}
    <button className="primary" disabled={busy||!chosen.length}>{busy?'Booking…':'Confirm booking · '+money(chosen.length*show.price)}</button>
  </form>
}
function Receipt({ticket:t,catalog:c}:{ticket:Ticket;catalog:Catalog}){
  const s=c.shows.find(s=>s.id===t.showId)
  return <article>
    <small>Ticket #{t.id} · {t.customer} · {t.cancelled?'Cancelled':'Confirmed'}</small>
    <h3>{c.movies.find(m=>m.id===s?.movieId)?.title || 'Show #'+t.showId}</h3>
    {s&&<p>{c.theatres.find(h=>h.id===s.theatreId)?.name} · {date(s.startsAt)} · {time(s.startsAt)} IST</p>}
    Seats {t.seats.join(', ')} · {money(t.total)}
  </article>
}
export function History({catalog,initial}:{catalog:Catalog;initial:string}){
  const [tickets,set]=useState<Ticket[]>(),[error,warn]=useState(''),[busy,wait]=useState(false)
  async function find(name:string){
    warn('');wait(true);set(undefined)
    try{set(await api<Ticket[]>('bookings?customer='+encodeURIComponent(name.trim())))}
    catch(e){warn((e as Error).message)}finally{wait(false)}
  }
  useEffect(()=>{if(initial) void find(initial)},[])
  return <><h2>My tickets</h2><p>Enter the exact booking name. Use demo names only.</p>
    <form className="row" onSubmit={e=>{e.preventDefault();void find(String(new FormData(e.currentTarget).get('name')))}}><input required name="name" placeholder="Booking name" defaultValue={initial}/><button className="primary" disabled={busy}>Find tickets</button></form>
    {error && <p role="alert">{error}</p>}{tickets?.length===0&&<p>No tickets found.</p>}
    {tickets?.map(t=><section key={t.id}><Receipt ticket={t} catalog={catalog}/>
      {!t.cancelled && <button disabled={busy} onClick={async()=>{
        if(!window.confirm('Cancel ticket #'+t.id+' and release all seats?'))return
        wait(true);warn('')
        try{const result=await api<Ticket>('bookings/'+t.id+'/cancel','PATCH');set(tickets.map(x=>x.id===t.id?result:x))}
        catch(e){warn((e as Error).message)}finally{wait(false)}
      }}>Cancel ticket</button>}</section>)}
  </>
}
