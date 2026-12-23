"""在隐藏 OpenGL 窗口运行原光影的真实三段光晕程序。对照前帧红、绿和中性颜色的影响。"""
from pathlib import Path
import sys,os,json
import numpy as np
R=Path(__file__).resolve().parent
W=R.parent
sys.path[:0]=[str(W/'sh/shader-src'),str(W/'sh/deps')]
from gpu import *
from OpenGL.GL.shaders import compileProgram,compileShader

def program(d,dim,step):
    prefix='shaders/'+dim+'composite'+str(step)+'.'
    return compileProgram(compileShader(preprocess(d,prefix+'vsh'),GL_VERTEX_SHADER),compileShader(preprocess(d,prefix+'fsh'),GL_FRAGMENT_SHADER))
def surface(width,height):
    texture=glGenTextures(1)
    glBindTexture(GL_TEXTURE_2D,texture)
    glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA16F,width,height,0,GL_RGBA,GL_FLOAT,None)
    for pname in (GL_TEXTURE_MIN_FILTER,GL_TEXTURE_MAG_FILTER):glTexParameteri(GL_TEXTURE_2D,pname,GL_LINEAR)
    for pname in (GL_TEXTURE_WRAP_S,GL_TEXTURE_WRAP_T):glTexParameteri(GL_TEXTURE_2D,pname,GL_CLAMP_TO_EDGE)
    return texture
def output(texture):
    glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,texture,0)
    glDrawBuffer(GL_COLOR_ATTACHMENT0)
    assert glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE
def fill(texture,rgb):
    output(texture)
    glClearColor(*rgb,1.)
    glClear(GL_COLOR_BUFFER_BIT)
def draw(prog,width,height,main,src,dst):
    glViewport(0,0,width,height)
    output(dst)
    glUseProgram(prog)
    for name,value in [('viewWidth',width),('viewHeight',height)]:
        glUniform1f(glGetUniformLocation(prog,name),float(value))
    glUniform2f(glGetUniformLocation(prog,'texelSize'),1./width,1./height)
    for unit,tex in [(3,main),(6,src)]:
        glActiveTexture(GL_TEXTURE0+unit)
        glBindTexture(GL_TEXTURE_2D,tex)
        glUniform1i(glGetUniformLocation(prog,'colortex'+str(unit)),unit)
    glActiveTexture(GL_TEXTURE0)
    glBegin(GL_QUADS)
    for x,y in [(0,0),(1,0),(1,1),(0,1)]:
        glTexCoord2f(x,y)
        glVertex2f(2*x-1,2*y-1)
    glEnd()
    glUseProgram(0)
def trial(progs,width,height):
    fb=glGenFramebuffers(1)
    glBindFramebuffer(GL_FRAMEBUFFER,fb)
    main,a,b,dst=[surface(width,height)for _ in range(4)]
    try:
        samples=[]
        w2,h2=width//2,height//2
        for prev in [(0.,0.,0.),(1.,.03,.01),(.01,1.,.02)]:
            # 当前目标区域填充中性光，故意改变未写区域的历史值。
            for tex in (a,b,dst):fill(tex,prev)
            fill(main,(.1,.1,.1))
            glEnable(GL_SCISSOR_TEST)
            glScissor(0,0,int(width*.26+.5),int(height*.26+.5))
            fill(a,(.1,.1,.1))
            glDisable(GL_SCISSOR_TEST)
            draw(progs[0],width,height,main,a,b)
            draw(progs[1],width,height,main,b,a)
            draw(progs[2],width,height,main,a,dst)
            glReadBuffer(GL_COLOR_ATTACHMENT0)
            data=glReadPixels(0,0,w2,h2,GL_RGBA,GL_FLOAT)
            image=np.frombuffer(data,dtype=np.float32).reshape((h2,w2,4))[:,:,:3]
            assert np.isfinite(image).all() and (image.mean()>.01),image.mean()
            samples.append(image.copy())
        diff=np.maximum(np.abs(samples[1]-samples[0]),np.abs(samples[2]-samples[0])).max(axis=2)
        mask=diff>0.002
        where=np.argwhere(mask)
        return {'分辨率':[width,height],'历史残留像素':int(mask.sum()),'最左影响列':int(where[:,1].min())*2 if len(where) else None,
            '最大差异':round(float(diff.max()),6),'平均强度':round(float(samples[0].mean()),4)}
    finally:
        glDeleteFramebuffers(1,[fb])
        glDeleteTextures([main,a,b,dst])
def run():
    result={'设备':device,'试验':{}}
    up=Path(os.environ.get('JURASSIC_UPSTREAM',W/'sh/upstream'))
    packs=Path(os.environ.get('JURASSIC_SHADERPACKS',R/'shader-stage/shaderpacks'))
    for kind,path in [('原始',up),('修复',packs)]:
        d=read_original(path/'Chocapic13_V9_Ultra.zip')
        # 同样的程序在所有六档打包时都应覆盖三维度两道写入区。
        if kind=='修复':
            revisions={}
            for jar in sorted(path.glob('Chocapic13_V9_*.zip')):
                lib=read_original(jar)
                touched=[k for k,b in lib.items()if k.endswith(('composite11.vsh','composite12.vsh')) and b'14.0/viewWidth' in b and b'4.0/viewHeight' in b]
                revisions[jar.name]=len(touched)
            result['各档保护程序数']=revisions
            if '--strict' in sys.argv:assert len(revisions)==6 and set(revisions.values())=={6},revisions
        for dim in ['world1/','world-1/','']:
            row=[]
            programs=[program(d,dim,stage) for stage in [11,12,14]]
            try:
                for width,height in [(854,480),(960,540),(1279,719),(1366,768),(1920,1080)]:
                    row.append(trial(programs,width,height))
                print(kind,dim or '主世界',[(v['历史残留像素'],v['最左影响列'],v['最大差异']) for v in row],flush=True)
            finally:
                for prog in programs:glDeleteProgram(prog)
            result['试验'][kind+(dim or '主世界')]=row
    (R/'bloom_proof.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf8')
    if '--strict' in sys.argv:
        assert result['试验']['原始world1/'][0]['历史残留像素']>0
        assert not any(v['历史残留像素']for k,series in result['试验'].items()if k.startswith('修复')for v in series)
if __name__=='__main__':
    try:run()
    finally:glfw.destroy_window(w);glfw.terminate()

