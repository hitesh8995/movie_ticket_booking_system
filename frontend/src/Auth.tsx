import {useState} from 'react'
import {api,Profile} from './api'
import {ShieldCheck, UserRound} from 'lucide-react'

export function Auth({delivery,success}:{delivery:string;success:(p:Profile)=>void}){
  const [step,change]=useState<'login'|'register'|'verify'>('login')
  const [email,address]=useState(''),[error,warn]=useState(''),[busy,wait]=useState(false)
  const [notice,inform]=useState('')
  const verifying=step==='verify'
  return <form className="auth" onSubmit={async e=>{
    e.preventDefault()
    const fields=new FormData(e.currentTarget)
    const password=String(fields.get('password'))
    warn('');inform('');wait(true)
    try {
      if(step==='login'){
        await api('auth/login','POST',new URLSearchParams({email:email.trim(),password}))
        success(await api<Profile>('auth/session'))
      } else if(step==='register'){
        await api('auth/register','POST',{email:email.trim(),password})
        change('verify')
      } else {
        await api('auth/verify','POST',{code:fields.get('code')})
        change('login');inform('Email verified. Sign in with your new password.')
      }
    }catch(e){warn((e as Error).message)}finally{wait(false)}
  }}>
    <div className="kicker">{verifying?<ShieldCheck/>:<UserRound/>} FRAMEHOUSE</div>
    <h2>{verifying?'Verify your email':step==='login'?'Welcome back':'Create an account'}</h2>
    <p>{verifying?'Enter the six-digit code for '+email+'. It expires in 10 minutes.':
      step==='login'?'Sign in as a customer or cinema administrator.':'Verify your email to book seats and manage your tickets.'}</p>
    {verifying?<>{delivery==='mailpit'?<p>Demo inbox · <a href="http://localhost:8025" target="_blank" rel="noreferrer">Open Mailpit</a></p>:delivery==='console'?<p>Local demo · Read the code in the Spring Boot terminal.</p>:null}
      <label>Verification code<input name="code" autoComplete="one-time-code" required inputMode="numeric" pattern="[0-9]{6}" maxLength={6}/></label></>:
      <><label>Email<input type="email" value={email} onChange={e=>address(e.target.value)} required autoComplete="username" maxLength={200}/></label>
      <label>Password<input name="password" type="password" required autoComplete={step==='login'?'current-password':'new-password'} minLength={step==='register'?10:1} maxLength={72}/></label>
      {step==='register'&&<small>At least 10 characters, up to 72 UTF-8 bytes.</small>}</>}
    {notice&&<p role="status">{notice}</p>}
    {error&&<p role="alert">{error}</p>}
    <button className="primary" disabled={busy}>{busy?'Please wait…':step==='login'?'Sign in':verifying?'Verify email':'Send code'}</button>
    <button className="link" type="button" disabled={busy} onClick={()=>{change(step==='login'?'register':verifying?'register':'login');warn('');inform('')}}>
      {step==='login'?'Create customer account':verifying?'Request another code':'Back to sign in'}</button>
  </form>
}
