import React, { useEffect, useState } from 'react'

export default function Health() {
  const [txt, setTxt] = useState('loading...')
  useEffect(()=>{
    fetch('/actuator/health').then(r=>r.json()).then(j=>setTxt(JSON.stringify(j))).catch(()=>setTxt('error'))
  },[])
  return <pre style={{ padding: 24, minHeight: 'calc(100vh - 60px - 32px)' }}>{txt}</pre>
}


