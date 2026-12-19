import test from 'node:test';
import assert from 'node:assert/strict';
import {book,progress,load,save,exportBackup,importBackup,recommendations,searchBooks} from './data.mjs';
test('validates pages and distinguishes zero from unknown',()=>{assert.equal(progress(book({title:'Livro',totalPages:150})),null);assert.equal(progress(book({title:'Livro',page:0,totalPages:150})),0);assert.throws(()=>book({title:'Livro',page:8,totalPages:7}));assert.throws(()=>book({title:'Livro',page:2.2}));});
test('only permits HTTPS covers and bounds stored fields',()=>{assert.equal(book({title:' Livro ',cover:'javascript:alert(1)'}).cover,'');assert.equal(book({title:' Livro '}).title,'Livro');});
test('backup round trip and local persistence',()=>{const m=new Map();Object.defineProperty(globalThis,'localStorage',{value:{setItem:(k,v)=>m.set(k,v),getItem:k=>m.get(k)},configurable:true});const data=[book({title:'Livro',notes:'Notas'})];assert.deepEqual(importBackup(exportBackup(data)),data);save(data);assert.deepEqual(load(),data);assert.throws(()=>importBackup(exportBackup([...data,...data])));});
test('recommendations rank shared tags and omit owned titles',()=>{const r=recommendations([book({title:'Dom Casmurro',tags:['aventura'],status:'reading'})]);assert.equal(r[0].title,'O Hobbit');assert.ok(!r.some(b=>b.title==='Dom Casmurro'));});
test('offline lookup handles accent normalization',async()=>{globalThis.fetch=async()=>{throw Error('offline');};const r=await searchBooks('capitaes');assert.equal(r[0].title,'Capitães da Areia');});
