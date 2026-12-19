const KEY='meus-livros.v1';
const clean=(x,n)=>typeof x==='string'?x.trim().slice(0,n):'';
function num(raw,label,minimum){if(raw==null||raw==='')return null; const n=Number(raw); if(!Number.isSafeInteger(n)||n<minimum||n>100000)throw new Error(label);return n;}
function coverURL(input){try{const u=new URL(input);return u.protocol==='https:'&&!u.username&&!u.password?u.href:'';}catch{return '';}}
export function book(x={}){
 const title=clean(x.title,180); if(!title)throw new Error('Informe o título.');
 const totalPages=num(x.totalPages,'O total deve ser um número inteiro positivo.',1);
 let page=num(x.page,'Informe uma página inteira maior ou igual a zero.',0);
 if(totalPages!==null&&page!==null&&page>totalPages)throw new Error('A página atual não pode passar do total.');
 const status=['reading','want','done'].includes(x.status)?x.status:'want';
 if(status==='done'&&page===null&&totalPages!==null)page=totalPages;
 return {id:clean(x.id,160)||(globalThis.crypto?.randomUUID?.()||Date.now()+'-'+Math.random().toString(36).slice(2)),title,author:clean(x.author,160),totalPages,page,status,cover:coverURL(x.cover),description:clean(x.description,1600),tags:[...new Set((Array.isArray(x.tags)?x.tags:typeof x.tags==='string'?x.tags.split(','):[]).map(t=>clean(t,48)).filter(Boolean))].slice(0,20),notes:clean(x.notes,10000),updatedAt:clean(x.updatedAt,40)||new Date().toISOString()};
}
export const progress=b=>b.totalPages&&b.page!=null?Math.round(100*b.page/b.totalPages):null;
export function exportBackup(books){return JSON.stringify({app:'meus-livros',version:1,books},null,2);}
export function importBackup(text){
 if(typeof text!=='string'||text.length>8000000)throw new Error('Arquivo de backup muito grande.');
 let data; try{ data=JSON.parse(text); }catch{throw new Error('O arquivo não é um JSON válido.');}
 if(data?.app!=='meus-livros'||data.version!==1||!Array.isArray(data.books)||data.books.length>3000)throw new Error('Formato de backup não reconhecido.');
 const records=data.books.map((b,i)=>{if(!b||typeof b!=='object')throw new Error('Livro inválido na posição '+(i+1)+'.'); return book(b);});
 if(new Set(records.map(b=>b.id)).size!==records.length)throw new Error('O backup contém livros duplicados.');
 return records;
}
export function load(){try{const s=localStorage.getItem(KEY);return s?importBackup(s):[];}catch{return [];}}
export function save(books){const json=exportBackup(books.map(book)); importBackup(json); localStorage.setItem(KEY,json);return books;}
const catalog=[
 ['dom-casmurro','Dom Casmurro','Machado de Assis','Um narrador revisita o próprio passado. O prazer está em desconfiar da versão que ele conta.',['clássico','psicológico','memória']],
 ['hora-estrela','A Hora da Estrela','Clarice Lispector','Uma jovem alagoana vive no Rio de Janeiro e um narrador tenta encontrar as palavras para contar sua história.',['clássico','identidade','psicológico']],
 ['capitaes','Capitães da Areia','Jorge Amado','Um grupo de jovens faz das ruas de Salvador a sua casa. Amizade e desigualdade atravessam o retrato da cidade.',['clássico','juventude','amizade']],
 ['quarto','Quarto de Despejo','Carolina Maria de Jesus','Um diário que acompanha o cotidiano de uma escritora, mãe e catadora na favela do Canindé.',['diário','memória','social']],
 ['orgulho','Orgulho e Preconceito','Jane Austen','Diálogos afiados e primeiras impressões nem tão confiáveis em uma comédia sobre família, classe e afeto.',['clássico','romance','família']],
 ['cartas','Cartas a um Jovem Poeta','Rainer Maria Rilke','Cartas sobre criação, solidão e a paciência necessária para conviver com perguntas sem resposta.',['cartas','identidade','introspectivo']],
 ['olhos','Olhos d’Água','Conceição Evaristo','Contos em torno de memória, afeto e sobrevivência, com vozes que permanecem depois da última página.',['contos','memória','família']],
 ['sherlock','Um Estudo em Vermelho','Arthur Conan Doyle','O primeiro encontro de Holmes e Watson dá início a uma investigação em Londres.',['clássico','mistério','investigação']],
 ['hobbit','O Hobbit','J. R. R. Tolkien','Um hobbit sai do conforto de casa para acompanhar uma companhia de anões em uma jornada.',['fantasia','aventura','amizade']],
 ['david-copperfield','David Copperfield','Charles Dickens','Um romance de formação que segue David da infância à vida adulta. A escola, as amizades, a família e os amores ganham peso próprio ao longo da vida dele.',['clássico','juventude','amizade','família','escola','romance']],
 ['amiga-genial','A Amiga Genial','Elena Ferrante','Duas amigas crescem num bairro de Nápoles. A escola abre caminhos diferentes para elas, enquanto famílias e vizinhos continuam marcando cada escolha.',['juventude','amizade','família','escola','identidade']],
 ['grandes-esperancas','Grandes Esperanças','Charles Dickens','Pip narra como a expectativa de subir na vida muda seus afetos, amizades e a relação com quem o criou.',['clássico','juventude','família','romance','memória']]
].map(([id,title,author,description,tags])=>book({id,title,author,description,tags}));
export const demoBooks=[...catalog.slice(0,4)].map((b,i)=>({...b,status:['reading','want','done','want'][i],totalPages:i===0?224:null,page:i===0?72:null}));
const norm=s=>(s||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase();
const matchLocal=q=>catalog.filter(b=>q.split(/\s+/).every(w=>norm([b.title,b.author,...b.tags].join(' ')).includes(w)));
export function recommendations(books=[]){
 const owned=new Set(books.map(b=>norm(b.title)));
 const weights=new Map();
 for(const b of books)for(const tag of b.tags||[]){const k=norm(tag);weights.set(k,(weights.get(k)||0)+(b.status==='want'?1:3));}
 return catalog.filter(b=>!owned.has(norm(b.title))).map(b=>{const matches=b.tags.filter(t=>weights.has(norm(t)));return {...b,score:matches.reduce((s,t)=>s+weights.get(norm(t)),0),reason:matches.length?'Temas em comum: '+matches.join(', ')+'.':'Da seleção inicial: '+b.tags.slice(0,2).join(' e ')+'.'};}).sort((a,b)=>b.score-a.score).slice(0,6);
}
export async function searchBooks(query){
 const q=clean(query,180); if(q.length<2)return [];
 const local=matchLocal(norm(q));
 try{
 const res=await fetch('https://openlibrary.org/search.json?'+new URLSearchParams({q,limit:9,fields:'key,title,author_name,number_of_pages_median,cover_i,subject'}),{signal:AbortSignal.timeout(4000),credentials:'omit',referrerPolicy:'no-referrer'});
 if(!res.ok)throw new Error('Busca indisponível');
 const docs=(await res.json()).docs||[];
 return [...docs.filter(d=>d.title).map(d=>book({id:d.key,title:d.title,author:d.author_name?.join(', '),totalPages:Number.isInteger(d.number_of_pages_median)&&d.number_of_pages_median>0&&d.number_of_pages_median<=100000?d.number_of_pages_median:null,cover:Number.isInteger(d.cover_i)?'https://covers.openlibrary.org/b/id/'+d.cover_i+'-M.jpg':'',description:'Edição encontrada na Open Library. Confira o total de páginas na sua edição.',tags:(d.subject||[]).slice(0,5)})),...local.filter(b=>!docs.some(d=>norm(d.title)===norm(b.title)))];
 }catch{return local;}
}
