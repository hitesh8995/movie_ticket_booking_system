import {createRoot} from 'react-dom/client'
import {useEffect,useState} from 'react'
import {ChevronLeft,ChevronRight,Search,MapPin,Ticket,Clapperboard,Clock3,Globe2,X} from 'lucide-react'
import {Auth} from './Auth'
import {api,Profile,Catalog,Movie,Theatre,Show} from './api'
import {Booking,History} from './Tickets'
import {Manage} from './Manage'
import './style.css'

const art: Record<string,string[]> = {
  'Lunar Drift':['suit','Sci-Fi','A stranded astronaut has one last chance to find a way home before the moon slips into darkness.'],
  'Neon Hours':['tokyo','Thriller','A missing passenger sends a late-night driver across a city full of secrets.'],
  'A Summer Away':['coast','Romance','One summer on the coast brings two old friends back to a promise they made years ago.'],
  'The Ascent':['peaks','Adventure','Two climbers race the storm on a route that has never been crossed.'],
  'Afterglow':['road','Drama','A band reunites for one final concert in the city where it all began.']
}
const duration=(m:Movie)=>Math.floor(m.durationMinutes/60)+'h '+m.durationMinutes%60+'m'
function App(){
  const [catalog,setCatalog]=useState<Catalog>({movies:[],theatres:[],shows:[]})
  const [page,go]=useState('Movies'),[city,location]=useState('Hyderabad')
  const [query,search]=useState(''),[lang,filter]=useState('All languages')
  const [index,slide]=useState(0),[movie,select]=useState<Movie>()
  const [error,warn]=useState(''),[loading,load]=useState(true)
  const [profile,setProfile]=useState<Profile>()
  const [login,open]=useState(false)
  const admin=profile?.role==='ADMIN', user=profile?.role==='USER'
  const tabs=admin?['Movies','Manage']:user?['Movies','My tickets']:['Movies']
  function book(m:Movie){
    if(admin){go('Manage');return}
    select(m)
    if(!user) open(true)
  }
  useEffect(()=>{
    const reset=()=>{window.location.reload()}
    window.addEventListener('session-changed', reset)
    api<Profile>('auth/session').then(setProfile).catch(e=>warn(e.message))
    return ()=>window.removeEventListener('session-changed',reset)
  },[])
  async function refresh(){
    const [movies,theatres,shows]=await Promise.all([api<Movie[]>('movies'),api<Theatre[]>('theatres'),api<Show[]>('shows')])
    setCatalog({movies,theatres,shows})
    if(theatres.length && !theatres.some(t=>t.city===city)) location(theatres[0].city)
    warn('')
  }
  useEffect(()=>{refresh().catch(e=>warn(e.message)).finally(()=>load(false))},[])
  const {movies,theatres}=catalog
  const featured=movies[index%movies.length]
  const [image,genre,description]=art[featured?.title]||['space','Cinema','Choose a showtime to see available seats.']
  const visible=movies.filter(m=>m.title.toLowerCase().includes(query.trim().toLowerCase()) && (lang==='All languages'||lang===m.language))
  return <>
    <header><div className="wrap bar">
      <button className="brand" onClick={()=>{go('Movies');slide(0);search('');filter('All languages')}}><span className="logo"><i/><i/><i/></span>Framehouse</button>
      <nav>{tabs.map(p=><button key={p} className={p===page?'current':''} onClick={()=>go(p)}>{p}</button>)}</nav>
      <label className="city"><MapPin size={17}/><select aria-label="City" value={city} onChange={e=>location(e.target.value)}>
        {[...new Set(theatres.map(t=>t.city))].map(c=><option key={c}>{c}</option>)}
      </select></label>
    <div className="identity">{user||admin?<><small title={profile?.email}>{admin?'Admin':'Customer'} · {profile?.email}</small><button onClick={async()=>{
        try {await api('auth/logout','POST'); window.location.reload()} catch(e){warn((e as Error).message)}
      }}>Log out</button></>:<button className="primary" disabled={!profile} onClick={()=>open(true)}>Sign in</button>}</div>
    </div></header>
    <main className="wrap">
    {error && <p role="alert">{error} <button onClick={()=>refresh().catch(e=>warn(e.message))}>Retry</button></p>}
    {loading?'Loading films…':admin&&page==='Manage'?<Manage catalog={catalog} refresh={refresh}/>:
    user&&page==='My tickets'?<History catalog={catalog}/>:!featured&&!admin?<p>No films scheduled yet.</p>:!featured?<button className="primary" onClick={()=>go('Manage')}>Add your first movie</button>:<>
      <section className="hero" style={{backgroundImage:'url(/'+image+'.jpg)'}}>
        <div className="copy">
          <div className="kicker"><span/> SPOTLIGHT</div>
          <h1>{featured.title}</h1>
          <div className="meta"><b>{genre}</b><Globe2 size={15}/>{featured.language}<Clock3 size={15}/>{duration(featured)}</div>
          <p>{description}</p>
          <button className="primary" onClick={()=>book(featured)}><Ticket size={19}/> {admin?'Manage cinema':'Book tickets'}</button>
        </div>
        <div className="pager"><button aria-label="Previous movie" onClick={()=>slide((index+movies.length-1)%movies.length)}><ChevronLeft/></button>
        {index+1} / {movies.length}
        <button aria-label="Next movie" onClick={()=>slide((index+1)%movies.length)}><ChevronRight/></button></div>
      </section>
      <div className="toolbar"><h2>Now showing</h2>
      <label className="search"><Search size={18}/><input placeholder="Search movies" value={query} onChange={e=>search(e.target.value)}/></label>
      <select aria-label="Language" value={lang} onChange={e=>filter(e.target.value)}>{['All languages',...new Set(movies.map(m=>m.language))].map(l=><option key={l}>{l}</option>)}</select></div>
      {!visible.length && <p>No matching films. Try a different title or language.</p>}
      <div className="grid">{visible.map(m=><button className="card" key={m.id} onClick={()=>book(m)}>
        <div className="poster" style={{backgroundImage:'url(/'+(art[m.title]?.[0]||'space')+'.jpg)'}}>
        <span>{art[m.title]?.[1]||'Cinema'}</span><strong>{m.title}</strong></div>
        <h3>{m.title}</h3><small>{m.language} · {duration(m)}</small></button>)}</div>
    </>}
    </main>
    {login&&profile&&<Overlay close={()=>{open(false);select(undefined)}}><Auth delivery={profile.delivery} success={p=>{
      setProfile(p);open(false);if(p.role==='ADMIN'){select(undefined);go('Manage')}
    }}/></Overlay>}
    {movie&&user&&<Overlay close={()=>select(undefined)}><Booking movie={movie} city={city} catalog={catalog} history={()=>{select(undefined);go('My tickets')}}/></Overlay>}
    <footer className="wrap"><Clapperboard size={16}/> Framehouse Cinema · All showtimes in IST</footer>
  </>
}
function Overlay({children,close}:{children:React.ReactNode;close:()=>void}){
  return <dialog ref={el=>{if(el&&!el.open)el.showModal()}} onCancel={close} aria-label="Framehouse dialog">
    <button className="close" aria-label="Close" onClick={close}><X/></button>{children}
  </dialog>
}
createRoot(document.getElementById('root')!).render(<App/>)
