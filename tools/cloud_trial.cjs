process.env.DEBUG='';
const path=require('node:path'),fs=require('node:fs');
const root=path.resolve(__dirname,'..');
const cli=path.join(root,'tests/firestore/node_modules/firebase-tools/lib');
const {configstore}=require(path.join(cli,'configstore.js'));
const {getAccessToken}=require(path.join(cli,'auth.js'));
const project='pingwinek-c547c', app='1:646700970307:android:28f79497d048f384a7bff6';
const result={date:new Date().toISOString(),project,scope:'Real-service security rules trial, not native synchronization',tests:[],cleanup:false};
(async()=>{
  const credentials=await getAccessToken(configstore.get('tokens').refresh_token,['https://www.googleapis.com/auth/cloud-platform','https://www.googleapis.com/auth/firebase']);
  const admin=credentials.access_token;
  async function req(url,token,method='GET',body){
    const r=await fetch(url,{method,headers:{...(token?{Authorization:`Bearer ${token}`} : {}),'Content-Type':'application/json'},body:body===undefined?undefined:JSON.stringify(body)});
    const data=await r.json().catch(()=>({})); return {status:r.status,data};
  }
  const config=await req(`https://firebase.googleapis.com/v1beta1/projects/${project}/androidApps/${app}/config`,admin);
  if(config.status!==200)throw Error('SDK configuration unavailable: '+config.status);
  const sdk=JSON.parse(Buffer.from(config.data.configFileContents,'base64').toString('utf8'));
  // Public application configuration; no OAuth credentials are written here.
  fs.mkdirSync(path.join(root,'config'),{recursive:true});
  fs.writeFileSync(path.join(root,'config/google-services.json'),JSON.stringify(sdk,null,2));
  const key=sdk.client.find(c=>c.client_info.android_client_info.package_name==='pl.edu.pwr.penguin').api_key[0].current_key;
  const users=[],docs=[];
  const base=`https://firestore.googleapis.com/v1/projects/${project}/databases/(default)/documents/`;
  const group='m7trial-'+Date.now();
  function record(name,condition,actual){result.tests.push({name,status:condition?'PASS':'FAIL',actual});console.log(name+': '+(condition?'PASS':'FAIL'));if(!condition)throw Error('Failed '+name);}
  async function seed(doc,fields){const r=await req(base+doc,admin,'PATCH',{fields});if(r.status!==200)throw Error('Seed failed '+r.status);docs.push(doc);}
  try{
    for(let i=0;i<3;i++){
      const r=await req('https://identitytoolkit.googleapis.com/v1/accounts:signUp?key='+key,null,'POST',{returnSecureToken:true});
      if(r.status!==200)throw Error('Anonymous sign-in failed '+r.status+' '+(r.data.error?.message||''));
      users.push({uid:r.data.localId,token:r.data.idToken});
    }
    const [a,b,c]=users;
    await seed(`users/${a.uid}`,{trial:{booleanValue:true}});
    await seed(`users/${a.uid}/entries/private`,{amount:{integerValue:'8'}});
    await seed(`users/${b.uid}/entries/private`,{amount:{integerValue:'6'}});
    await seed(`groups/${group}`,{trial:{booleanValue:true}});
    for(const u of [a,b])await seed(`groups/${group}/members/${u.uid}`,{role:{stringValue:'member'}});
    await seed(`groups/${group}/progress/today`,{habit:{stringValue:'Reading'},status:{stringValue:'DONE'}});
    const own=await req(base+`users/${a.uid}/entries/private`,a.token);
    record('C01-own-private-read',own.status===200,own.status);
    const partner=await req(base+`users/${a.uid}/entries/private`,b.token);
    record('C02-partner-private-denied',partner.status===403,partner.status);
    const anon=await req(base+`groups/${group}/progress/today`,null);
    record('C03-unauthenticated-denied',anon.status===403,anon.status);
    const reads=await Promise.all([a,b].map(u=>req(base+`groups/${group}/progress/today`,u.token)));
    record('C04-two-members-concurrent-public-read',reads.every(r=>r.status===200)&&JSON.stringify(reads[0].data.fields)===JSON.stringify(reads[1].data.fields),reads.map(r=>r.status));
    const stranger=await req(base+`groups/${group}/progress/today`,c.token);
    record('C05-stranger-group-denied',stranger.status===403,stranger.status);
    const writes=await Promise.all([a,b].map(u=>req(base+`groups/${group}/progress/today`,u.token,'PATCH',{fields:{points:{integerValue:'9999'}}})));
    record('C06-concurrent-forged-writes-denied',writes.every(r=>r.status===403),writes.map(r=>r.status));
    const retry=await req(base+`groups/${group}/progress/today`,a.token,'PATCH',{fields:{points:{integerValue:'9999'}}});
    const unchanged=await req(base+`groups/${group}/progress/today`,a.token);
    record('C07-retry-does-not-change-public-state',retry.status===403&&unchanged.data.fields.status.stringValue==='DONE'&&!unchanged.data.fields.points,[retry.status,unchanged.status]);
    await req(base+`groups/${group}/members/${b.uid}`,admin,'DELETE');
    const revoked=await req(base+`groups/${group}/progress/today`,b.token);
    record('C08-membership-revocation-denies-existing-session',revoked.status===403,revoked.status);
  }finally{
    let clean=true;
    for(const doc of docs.reverse()){const r=await req(base+doc,admin,'DELETE');if(![200,404].includes(r.status))clean=false;}
    for(const u of users){const r=await req('https://identitytoolkit.googleapis.com/v1/accounts:delete?key='+key,null,'POST',{idToken:u.token});if(r.status!==200)clean=false;}
    result.cleanup=clean;
    fs.writeFileSync(path.join(root,'evidence/cloud-rules-trial.json'),JSON.stringify(result,null,2));
    console.log('Temporary fixtures and accounts cleanup: '+clean);
  }
})().catch(error=>{console.error(error.message);process.exitCode=1;});
