export type Movie = {id:number; title:string; language:string; durationMinutes:number}
export type Theatre = {id:number; name:string; city:string; capacity:number}
export type Show = {id:number; movieId:number; theatreId:number; startsAt:string; price:number}
export type Ticket = {id:number; customer:string; showId:number; seats:number[]; total:number; cancelled:boolean}
export type Catalog = {movies:Movie[]; theatres:Theatre[]; shows:Show[]}
export type Profile={role:'ADMIN'|'USER'|'GUEST';email:string;csrf:string;delivery:string}
let csrf=''
export async function api<T>(path:string, method='GET', data?:unknown): Promise<T> {
  const form=data instanceof URLSearchParams
  const headers:Record<string,string>={}
  if(method!=='GET') headers['X-CSRF-TOKEN']=csrf
  if(!form && data) headers['Content-Type']='application/json'
  const res=await fetch('/api/'+path,{method,headers,body:form?data:JSON.stringify(data)})
  const result=await res.text()
  const body=result && res.headers.get('content-type')?.includes('json') ? JSON.parse(result) : {}
  if(!res.ok){
    if(res.status===401 && path==='auth/login') throw new Error('Incorrect email or password.')
    if(res.status===401||res.status===403) {
      window.dispatchEvent(new Event('session-changed'))
      throw new Error('Session expired or access denied. Please sign in again.')
    }
    throw new Error(body.detail || 'Check the supplied values and try again.')
  }
  if(path==='auth/session') csrf=body.csrf
  return body
}
export const money=(n:number)=>'₹'+n.toLocaleString('en-IN',{maximumFractionDigits:2})
export const date=(s:string)=>new Date(s).toLocaleDateString('en-IN',{weekday:'short',day:'numeric',month:'short',timeZone:'Asia/Kolkata'})
export const time=(s:string)=>new Date(s).toLocaleTimeString('en-IN',{hour:'numeric',minute:'2-digit',timeZone:'Asia/Kolkata'})
export const dayKey=(s:string)=>new Date(s).toLocaleDateString('sv-SE',{timeZone:'Asia/Kolkata'})
