import re,sys,collections
s=open(sys.argv[1]).read();m=collections.defaultdict(set)
P=s[s.index("const P={"):];keys=set(re.findall(r"(\w+):'[Mm]",P[:P.index("}")]))
pairs=re.findall(r"ic\('(\w+)'\)\}([^<`$]+)",s)+re.findall(r"\['(\w+)','([^']+)'",s)+re.findall(r"(?:btn|it|big)\('(\w+)','([^']+)'",s)
for i,t in pairs:
    if i in keys: m[re.sub(r'^(New|A|An|Open the) ','',t.strip()).lower()].add(i)
SAME=[{'take a photo','take photo'},{'choose a photo','choose photo','add a photo','use a photo','change cover photo'},{'wishlist group','group'}]
for g in SAME:
    u=set().union(*(m[x] for x in g))
    for x in g: m[x]=u
bad={k:v for k,v in m.items() if len(v)>1}
print(len(m),'labels; more than one icon:',bad or 'none')
by=collections.defaultdict(set)
for k,v in m.items():
    for i in v: by[i].add(k)
for i in sorted(by): print(' ',i,':',', '.join(sorted(x for x in by[i] if x)))
d=dict(re.findall(r"(\w+):'([Mm][^']*)'",P[:P.index("}")]))
rev=collections.Counter(d.values());print('same drawing twice:',[k for k in d if rev[d[k]]>1] or 'none')
