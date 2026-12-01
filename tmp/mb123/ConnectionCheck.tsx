import {useEffect,useRef,useState} from 'react';
import {Button,InlineNotice} from './ui';
import {createApiClient} from '../lib/api/client';
import {getApiBaseUrl} from '../config/runtime';
import {checkConnection} from '../features/account/connection';
import type {ConnectionFeedback} from '../features/account/connection';
export function ConnectionCheck({disabled=false}:{disabled?:boolean}){
 const [busy,setBusy]=useState(false),[result,setResult]=useState<ConnectionFeedback>();const active=useRef<AbortController|null>(null);
 useEffect(()=>()=>{active.current?.abort();active.current=null;},[]);
 async function check(){if(active.current||disabled)return;const controller=new AbortController();active.current=controller;setBusy(true);setResult(undefined);try{const api=createApiClient({baseUrl:getApiBaseUrl(),token:()=>null,onUnauthorized:()=>{},timeoutMs:8000});const next=await checkConnection(api,controller.signal);if(active.current===controller)setResult(next);}catch{/* A cancelled check has no effect on the session. */}finally{if(active.current===controller){active.current=null;setBusy(false);}}}
 return <><Button secondary title={busy?'Đang kiểm tra kết nối…':'Kiểm tra kết nối'} disabled={disabled||busy} onPress={()=>void check()}/>{result&&<InlineNotice tone={result.connected?'info':'warning'} title={result.connected?'Máy chủ đã phản hồi':'Chưa thể kết nối'} description={result.message}/>}</>;
}
