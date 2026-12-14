import {useState, FormEvent} from 'react'
import {api,Catalog} from './api'
export function Manage({catalog,refresh}:{catalog:Catalog;refresh:()=>Promise<void>}){
  const [notice,set]=useState(''),[busy,wait]=useState(false)
  async function save(e:FormEvent<HTMLFormElement>){
    e.preventDefault()
    const form=e.currentTarget
    const data:Record<string,string|number>={}
    for(const [k,v] of new FormData(form)){
      if(['movieId','theatreId','durationMinutes','capacity','price'].includes(k))data[k]=Number(v)
      else data[k]=k==='startsAt'?new Date(v+':00+05:30').toISOString():String(v).trim()
    }
    wait(true);set('')
    try{
      const result=await api<{id:number}>(form.getAttribute('name')!,'POST',data)
      form.reset();set('Saved record #'+result.id)
      await refresh()
    }catch(e){set((e as Error).message)}finally{wait(false)}
  }
  return <><h2>Manage cinema</h2><p>Register a film and a screen, then schedule a show. Enter times in IST.</p>
    <strong role="status">{notice}</strong>
    <div className="manage">
      <form name="movies" onSubmit={save}><h3>New movie</h3>
        <label>Title<input name="title" required maxLength={150}/></label>
        <label>Language<input name="language" required maxLength={60}/></label>
        <label>Duration (minutes)<input type="number" min="1" max="600" required name="durationMinutes"/></label>
        <button disabled={busy} className="primary">Add movie</button></form>
      <form name="theatres" onSubmit={save}><h3>New theatre</h3>
        <label>Screen name<input required name="name" maxLength={150}/></label>
        <label>City<input required name="city" maxLength={100}/></label>
        <label>Seats<input required name="capacity" type="number" min="1" max="2000"/></label>
        <button disabled={busy} className="primary">Add theatre</button></form>
      <form name="shows" onSubmit={save}><h3>New show</h3>
        <label>Movie<select required name="movieId">{catalog.movies.map(m=><option value={m.id} key={m.id}>{m.title}</option>)}</select></label>
        <label>Theatre<select required name="theatreId">{catalog.theatres.map(h=><option key={h.id} value={h.id}>{h.name} · {h.city}</option>)}</select></label>
        <label>Showtime (IST)<input required type="datetime-local" name="startsAt"/></label>
        <label>Price (₹)<input required type="number" min="0.01" step="0.01" name="price"/></label>
        <button disabled={busy} className="primary">Schedule show</button></form>
    </div></>
}
