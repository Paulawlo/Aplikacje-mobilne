import {after,before,test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {initializeTestEnvironment,assertFails,assertSucceeds} from '@firebase/rules-unit-testing';
import {doc,getDoc,setDoc,deleteDoc,updateDoc,collection,getDocs} from 'firebase/firestore';

let env;
before(async()=>{
  env=await initializeTestEnvironment({projectId:'demo-pingwinek-m7',firestore:{rules:readFileSync(new URL('./fixtures/firestore-rc1.rules',import.meta.url),'utf8')}});
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async context=>{
    const db=context.firestore();
    for(const uid of ['alice','bob']) {
      await setDoc(doc(db,`users/${uid}/entries/day1`),{amount:uid==='alice'?4:12,points:8});
      await setDoc(doc(db,`groups/g1/members/${uid}`),{role:uid==='alice'?'admin':'member'});
    }
    await setDoc(doc(db,'groups/g1'),{name:'Pingwinki',zone:'Europe/Warsaw'});
    await setDoc(doc(db,'groups/g1/publicProgress/day1'),{habit:'Czytanie',status:'done'});
    await setDoc(doc(db,'groups/g1/penguins/p1'),{health:7});
    await setDoc(doc(db,'groups/g2'),{name:'Obca grupa'});
    await setDoc(doc(db,'groups/g2/members/eve'),{role:'admin'});
  });
});
after(async()=>{if(env) await env.cleanup()});
const user=uid=>env.authenticatedContext(uid).firestore();
const anon=()=>env.unauthenticatedContext().firestore();
test('FS01: oba konta czytają własne prywatne wpisy',async()=>{
  for(const uid of ['alice','bob']) await assertSucceeds(getDoc(doc(user(uid),`users/${uid}/entries/day1`)));
});
test('FS02: członek grupy nie czyta prywatnych danych partnera',async()=>{
  await assertFails(getDoc(doc(user('bob'),'users/alice/entries/day1')));
  await assertFails(getDoc(doc(user('alice'),'users/bob/entries/day1')));
});
test('FS03: anonim i obce konto nie czytają prywatnych danych',async()=>{
  for(const db of [anon(),user('eve')]) await assertFails(getDoc(doc(db,'users/alice/entries/day1')));
});
test('FS04: dwa konta równocześnie odczytują ten sam postęp',async()=>{
  const rows=await Promise.all(['alice','bob'].map(uid=>getDoc(doc(user(uid),'groups/g1/publicProgress/day1'))));
  assert.deepEqual(rows[0].data(),rows[1].data());
  assert.deepEqual(Object.keys(rows[0].data()).sort(),['habit','status']);
});
test('FS05: obcy i anonim nie czytają grupy ani awatara',async()=>{
  for(const db of [anon(),user('eve')]) for(const path of ['groups/g1','groups/g1/penguins/p1']) await assertFails(getDoc(doc(db,path)));
});
test('FS06: członek nie odczytuje innej grupy',async()=>{
  await assertFails(getDoc(doc(user('alice'),'groups/g2')));
});
test('FS07: samodzielne dopisanie członkostwa jest blokowane',async()=>{
  await assertFails(setDoc(doc(user('eve'),'groups/g1/members/eve'),{role:'admin'}));
});
test('FS08: klient nie zmienia zdrowia ani punktów',async()=>{
  await assertFails(updateDoc(doc(user('alice'),'groups/g1/penguins/p1'),{health:700}));
  await assertFails(updateDoc(doc(user('alice'),'users/alice/entries/day1'),{points:999}));
});
test('FS09: ponowienia i równoczesne próby zapisu nie omijają reguł',async()=>{
  await Promise.all(['alice','bob','alice','bob'].map(uid=>assertFails(setDoc(doc(user(uid),'groups/g1/publicProgress/day1'),{habit:'Czytanie',status:'forged'}))));
  assert.equal((await getDoc(doc(user('alice'),'groups/g1/publicProgress/day1'))).data().status,'done');
});
test('FS10: próba usunięcia cudzego wpisu jest blokowana',async()=>{
  await assertFails(deleteDoc(doc(user('bob'),'users/alice/entries/day1')));
});
test('FS11: lista prywatnych wpisów wyłącznie dla właściciela',async()=>{
  assert.equal((await assertSucceeds(getDocs(collection(user('alice'),'users/alice/entries')))).size,1);
  await assertFails(getDocs(collection(user('bob'),'users/alice/entries')));
});
test('FS12: utrata członkostwa odbiera dostęp istniejącemu kontu',async()=>{
  const db=user('bob');await assertSucceeds(getDoc(doc(db,'groups/g1')));
  await env.withSecurityRulesDisabled(async context=>deleteDoc(doc(context.firestore(),'groups/g1/members/bob')));
  await assertFails(getDoc(doc(db,'groups/g1')));
});
// These are rules tests. All client writes deliberately remain denied until
// a trusted backend exists. Passing here does not mean group sync works.
