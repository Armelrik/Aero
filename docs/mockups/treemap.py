# Portage exact de Treemap.layout (AeroKit) pour la carte du stockage.
def worst(row, side):
    s=sum(a for _,a in row)
    if s<=0 or side<=0: return float('inf')
    mx=max(a for _,a in row); mn=min(a for _,a in row)
    return max(side*side*mx/(s*s), (s*s)/(side*side*mn))
def place(row, r, out):
    x,y,w,h=r; s=sum(a for _,a in row)
    if w>=h:
        cw=s/h; yy=y
        for i,a in row: out[i]=(x,yy,cw,a/cw); yy+=a/cw
        return (x+cw,y,max(0,w-cw),h)
    rh=s/w; xx=x
    for i,a in row: out[i]=(xx,y,a/rh,rh); xx+=a/rh
    return (x,y+rh,w,max(0,h-rh))
def layout(items, r):
    items=sorted([i for i in items if i[1]>0], key=lambda t:-t[1]); tot=sum(v for _,v in items)
    sc=r[2]*r[3]/tot; q=[(i,v*sc) for i,v in items]; row=[]; out={}; rem=r
    while q:
        side=min(rem[2],rem[3])
        if not row or worst(row+[q[0]],side)<=worst(row,side): row.append(q.pop(0))
        else: rem=place(row,rem,out); row=[]
    if row: place(row,rem,out)
    return out
