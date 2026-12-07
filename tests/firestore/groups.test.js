import {initializeTestEnvironment,assertSucceeds,assertFails} from '@firebase/rules-unit-testing';
import {doc,setDoc,getDoc,updateDoc,writeBatch,serverTimestamp,Timestamp,deleteDoc,collection,getDocs,query,where,limit} from 'firebase/firestore';
import {readFileSync} from 'node:fs';
import {before,after,beforeEach,test} from 'node:test';
import assert from 'node:assert/strict';
let env;
before(async()=>{env=await initializeTestEnvironment({projectId:'demo-pingwinek-groups',firestore:{host:'127.0.0.1',port:8180,rules:readFileSync(new URL('../../backend/firestore.rules',import.meta.url),'utf8')}})});
after(async()=>{await env.cleanup()});
beforeEach(async()=>{await env.clearFirestore()});
const db=uid=>env.authenticatedContext(uid,{email:uid+'@example.invalid',firebase:{sign_in_provider:'password'}}).firestore();
const profile=uid=>({displayName:uid,groupId:null,pendingInviteHash:null});
const data=uid=>({name:'Razem',memberIds:[uid],memberNames:{[uid]:uid},adminIds:[uid],createdAt:serverTimestamp(),timeZoneId:'Europe/Warsaw'});
async function user(uid){await setDoc(doc(db(uid),'users',uid),profile(uid));return db(uid)}
async function create(uid,gid='g1') {const d=await user(uid),b=writeBatch(d);b.set(doc(d,'groups',gid),data(uid));b.update(doc(d,'users',uid),{groupId:gid});await b.commit();return d;}
const hash='a'.repeat(64);
async function invite(d,token=hash,gid='g1'){await setDoc(doc(d,'groupInvites',token),{groupId:gid,createdBy:'alice',createdAt:serverTimestamp(),usedBy:null,usedAt:null});}
async function join(uid,token=hash,gid='g1') {
 const d=db(uid);await updateDoc(doc(d,'users',uid),{pendingInviteHash:token});
 const current=(await getDoc(doc(d,'groups',gid))).data();
 const batch=writeBatch(d);
 batch.update(doc(d,'groups',gid),{memberIds:[...current.memberIds,uid],memberNames:{...current.memberNames,[uid]:uid}});
 batch.update(doc(d,'users',uid),{groupId:gid,pendingInviteHash:null});
 batch.update(doc(d,'groupInvites',token),{usedBy:uid,usedAt:serverTimestamp()});return batch.commit();
}
test('G01 własny profil, obcy i anonim',async()=>{const a=await user('alice');await assertSucceeds(getDoc(doc(a,'users','alice')));await assertFails(getDoc(doc(db('bob'),'users','alice')));await assertFails(setDoc(doc(env.unauthenticatedContext().firestore(),'users','x'),profile('x')))});
test('G02 atomowe utworzenie grupy',async()=>{const a=await create('alice');assert.equal((await getDoc(doc(a,'groups','g1'))).data().memberIds.length,1)});
test('G03 samodzielna zmiana groupId i grupa bez profilu blokowane',async()=>{const a=await user('alice');await assertFails(updateDoc(doc(a,'users','alice'),{groupId:'g1'}));await assertFails(setDoc(doc(a,'groups','g1'),data('alice')))});
test('G04 kod jednorazowy i atomowe dołączenie',async()=>{const a=await create('alice');await invite(a);await user('bob');await assertFails(getDoc(doc(db('bob'),'groups','g1')));await assertSucceeds(join('bob'));assert.deepEqual((await getDoc(doc(a,'groups','g1'))).data().memberIds,['alice','bob']);await user('eve');await assertFails(join('eve'))});
test('G05 brak podglądu grupy po przypadkowym hash',async()=>{await create('alice');const b=await user('bob');await updateDoc(doc(b,'users','bob'),{pendingInviteHash:'b'.repeat(64)});await assertFails(getDoc(doc(b,'groups','g1')))});
test('G06 podrobienie członkostwa bez zużycia zaproszenia',async()=>{const a=await create('alice');await invite(a);const b=await user('bob');await updateDoc(doc(b,'users','bob'),{pendingInviteHash:hash});const batch=writeBatch(b);batch.update(doc(b,'groups','g1'),{memberIds:['alice','bob'],memberNames:{alice:'alice',bob:'bob'}});batch.update(doc(b,'users','bob'),{groupId:'g1',pendingInviteHash:null});await assertFails(batch.commit())});
test('G07 wygasłe zaproszenie',async()=>{await create('alice');await env.withSecurityRulesDisabled(async c=>{await setDoc(doc(c.firestore(),'groupInvites',hash),{groupId:'g1',createdBy:'alice',createdAt:Timestamp.fromMillis(Date.now()-25*3600000),usedBy:null,usedAt:null})});await user('bob');await assertFails(join('bob'))});
test('G08 tylko administrator tworzy zaproszenie i role',async()=>{const a=await create('alice');await invite(a);const b=await user('bob');await join('bob');await assertFails(invite(b,'b'.repeat(64)));await assertFails(updateDoc(doc(b,'groups','g1'),{adminIds:['alice','bob']}));await assertSucceeds(updateDoc(doc(a,'groups','g1'),{adminIds:['alice','bob']}))});
test('G09 limit czterech członków i jednej grupy na osobę',async()=>{const a=await create('alice');for(const [i,uid] of ['bob','carol','dan'].entries()){await invite(a,String(i+1).repeat(64));await user(uid);await join(uid,String(i+1).repeat(64))}await invite(a,'4'.repeat(64));await user('eve');await assertFails(join('eve','4'.repeat(64)));const b=db('bob'),batch=writeBatch(b);batch.set(doc(b,'groups','g2'),data('bob'));batch.update(doc(b,'users','bob'),{groupId:'g2'});await assertFails(batch.commit())});
test('G10 prywatne pola i zdrowie nie mogą trafić do grupy',async()=>{const a=await create('alice');await assertFails(updateDoc(doc(a,'groups','g1'),{email:'private@example.invalid'}));await assertFails(setDoc(doc(a,'groups','g1','avatar','current'),{health:7}));await assertFails(updateDoc(doc(a,'groups','g1'),{points:999}))});
test('G11 odejście zwykłego członka odbiera dostęp',async()=>{const a=await create('alice');await invite(a);const b=await user('bob');await join('bob');const batch=writeBatch(b);batch.update(doc(b,'groups','g1'),{memberIds:['alice'],memberNames:{alice:'alice'},adminIds:['alice']});batch.update(doc(b,'users','bob'),{groupId:null,pendingInviteHash:null});await assertSucceeds(batch.commit());await assertFails(getDoc(doc(b,'groups','g1')))});
test('G12 ostatni administrator nie zostawia grupy bez administratora',async()=>{const a=await create('alice');await invite(a);await user('bob');await join('bob');const batch=writeBatch(a);batch.update(doc(a,'groups','g1'),{memberIds:['bob'],memberNames:{bob:'bob'},adminIds:[]});batch.update(doc(a,'users','alice'),{groupId:null,pendingInviteHash:null});await assertFails(batch.commit())});
test('G13 ostatnia osoba usuwa pustą grupę atomowo',async()=>{const a=await create('alice');const batch=writeBatch(a);batch.delete(doc(a,'groups','g1'));batch.update(doc(a,'users','alice'),{groupId:null,pendingInviteHash:null});await assertSucceeds(batch.commit());assert.equal((await getDoc(doc(a,'users','alice'))).data().groupId,null)});
test('G14 lista zaproszeń nie jest publiczna',async()=>{const a=await create('alice');await invite(a);await assertFails(getDocs(collection(db('bob'),'groupInvites')));await assertSucceeds(getDocs(query(collection(a,'groupInvites'),where('createdBy','==','alice'),limit(30))))});
test('G15 równoczesne zużycie jednego kodu ma jednego zwycięzcę',async()=>{const a=await create('alice');await invite(a);await user('bob');await user('carol');const result=await Promise.allSettled([join('bob'),join('carol')]);assert.equal(result.filter(x=>x.status==='fulfilled').length,1);assert.equal((await getDoc(doc(a,'groups','g1'))).data().memberIds.length,2)});
