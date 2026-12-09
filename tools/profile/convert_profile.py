import re,sys,os
src=sys.argv[1]; out=sys.argv[2]
prim={'void':'V','boolean':'Z','byte':'B','short':'S','char':'C','int':'I','long':'J','float':'F','double':'D'}
def ty(t):
    t=t.strip(); dims=0
    while t.endswith('[]'): dims+=1; t=t[:-2]
    b=prim.get(t) or 'L'+t.replace('.','/')+';'
    return '['*dims+b
pat=re.compile(r'^\t\t(\S+) (.+)\.([^.(]+|<init>|<clinit>)\((.*?)\)(\[.*?\])?,? ?$')
section=None; meth={}; classes=set()
for line in open(src,encoding='utf-8',errors='replace'):
    line=line.rstrip('\n')
    if line.startswith('\thot methods'): section='H'
    elif line.startswith('\tstartup methods'): section='S'
    elif line.startswith('\tpost startup methods'): section='P'
    elif line.startswith('\tclasses-no-preload'): section='C'
    elif line.startswith('\tclasses'): section='C'
    elif line.startswith('base.apk') or line.startswith('==='): section=None
    elif section and section in 'HSP' and line.startswith('\t\t'):
        m=pat.match(line)
        if not m: continue
        ret,cls,name,args,_=m.groups()
        a=''.join(ty(x) for x in args.split(', ') if x) if args else ''
        key='L'+cls.replace('.','/')+';->'+name+'('+a+')'+ty(ret)
        meth.setdefault(key,set()).add(section)
    elif section=='C' and line.startswith('		'):
        classes.add('L'+line.strip().replace('.','/')+';')
# Compose, lifecycle, room, activity and core ship their own profiles; only our code and Kotlin are recorded here.
ok=re.compile(r'^L(com/grabprep|kotlin|kotlinx)')
lines=[]
for k,s in meth.items():
    if not ok.match(k): continue
    flags=''.join(f for f in 'HSP' if f in s)
    if flags=='H' and not k.startswith('Lcom/grabprep'): continue
    lines.append(flags+k)
lines.sort(key=lambda l:l.lstrip('HSP'))
cl=sorted(c for c in classes if ok.match(c))
open(out,'w',encoding='utf-8',newline='\n').write('# Recorded on an emulator with the app opened, scrolled, searched and cooked from (see tools/profile/README.md).\n'+'\n'.join(lines)+'\n'+'\n'.join(cl)+'\n')
print(len(meth),len(lines),len(cl),os.path.getsize(out))
