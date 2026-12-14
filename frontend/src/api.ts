export type Movie = {id:number; title:string; language:string; durationMinutes:number}
export type Theatre = {id:number; name:string; city:string; capacity:number}
export type Show = {id:number; movieId:number; theatreId:number; startsAt:string; price:number}
export type Ticket = {id:number; customer:string; showId:number; seats:number[]; total:number; cancelled:boolean}
export type Catalog = {movies:Movie[]; theatres:Theatre[]; shows:Show[]}
export async function api<T>(path:string, method='GET', data?:unknown): Promise<T> {
  const res = await fetch('/api/'+path, {method, headers:{'Content-Type':'application/json'}, body:JSON.stringify(data)})
  const body = await res.json()
  if(!res.ok) throw new Error(body.detail || (res.status===400?'Check the form values and choose a future showtime.':'Request failed. Please try again.'))
  return body
}
export const money=(n:number)=>'₹'+n.toLocaleString('en-IN',{maximumFractionDigits:2})
export const date=(s:string)=>new Date(s).toLocaleDateString('en-IN',{weekday:'short',day:'numeric',month:'short',timeZone:'Asia/Kolkata'})
export const time=(s:string)=>new Date(s).toLocaleTimeString('en-IN',{hour:'numeric',minute:'2-digit',timeZone:'Asia/Kolkata'})
export const dayKey=(s:string)=>new Date(s).toLocaleDateString('sv-SE',{timeZone:'Asia/Kolkata'})
