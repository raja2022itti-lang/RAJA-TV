#!/usr/bin/env python3
"""Generate draft review candidates from a locally authorized video (never uploads the video).
A vision classifier only suggests likely adult imagery, not a reliable censorship verdict.
An optional SRT and operator-maintained keyword list suggest language candidates.
Every result remains a draft until a human reviews the full exact source version.
"""
import argparse, json, math, re, shutil, subprocess, tempfile
from pathlib import Path

def candidate_ranges(points, duration_ms, sample_ms=500):
    ranges=[]
    for at in sorted(set(points)):
        if at < 0 or at >= duration_ms: continue
        start=max(0, at-sample_ms); end=min(duration_ms,at+2*sample_ms)
        if ranges and start <= ranges[-1]["end_ms"]:
            ranges[-1]["end_ms"]=max(ranges[-1]["end_ms"], end)
        else:
            ranges.append({"start_ms":start,"end_ms":end,"category":"sexual"})
    return ranges

def timestamp(s):
    h,m,sec,ms=map(int,re.split(r'[:,.]',s)); return ((h*60+m)*60+sec)*1000+ms

def subtitle_candidates(path, words, duration):
    if not path or not words:return []
    result=[]
    patterns=[re.compile(r'(?<!\w)'+re.escape(w.strip())+r'(?!\w)',re.I) for w in words if w.strip()]
    for block in re.split(r'\n\s*\n',Path(path).read_text(encoding='utf-8-sig')):
        m=re.search(r'(\d\d:\d\d:\d\d[,\.]\d{3})\s*-->\s*(\d\d:\d\d:\d\d[,\.]\d{3})',block)
        if not m or not any(p.search(block[m.end():]) for p in patterns):continue
        a,b=timestamp(m.group(1)),min(duration,timestamp(m.group(2)))
        if 0<=a<b:result.append({"start_ms":a,"end_ms":b,"category":"language"})
    return result

def duration_of(video):
    p=subprocess.run(["ffprobe","-v","error","-show_entries","format=duration","-of","json",str(video)],capture_output=True,check=True,text=True)
    n=float(json.loads(p.stdout)["format"]["duration"])
    if not math.isfinite(n) or n<1 or n>43200:raise ValueError("Unsupported duration")
    return round(n*1000)

def visual_candidates(video, duration, hz, threshold, model):
    from PIL import Image
    from transformers import pipeline
    detector=pipeline("image-classification",model=model,trust_remote_code=False,device=-1)
    result=[]
    # Output timestamps are sample indexes. Padding and full review handle the sampling uncertainty.
    with tempfile.TemporaryDirectory(prefix="raja-safe-") as d:
        subprocess.run(["ffmpeg","-nostdin","-v","error","-i",str(video),"-an","-vf",f"fps={hz},scale=320:-2","-q:v","4",str(Path(d)/"%08d.jpg")],check=True)
        files=sorted(Path(d).glob("*.jpg"))
        for offset in range(0,len(files),8):
            batch=[]
            for path in files[offset:offset+8]:
                with Image.open(path) as im:batch.append(im.convert("RGB"))
            # Model card labels include a binary nsfw classifier; no claim of other categories.
            outputs=detector(batch,top_k=None)
            for i, scores in enumerate(outputs):
                score=next((float(s["score"]) for s in scores if s["label"].casefold()=="nsfw"),None)
                if score is None:raise ValueError("Unknown classifier label set; stop and review.")
                if score>=threshold:result.append(round((offset+i)*1000/hz))
    return candidate_ranges(result,duration,round(1000/hz))

def main():
    a=argparse.ArgumentParser()
    a.add_argument("video",type=Path);a.add_argument("--server-id",type=int,required=True);a.add_argument("--key",required=True)
    a.add_argument("--version",required=True);a.add_argument("--authorized",action="store_true",required=True,help="confirm you are authorized to analyze the local file")
    a.add_argument("--srt",type=Path);a.add_argument("--keywords",type=Path)
    a.add_argument("--fps",type=float,default=2);a.add_argument("--threshold",type=float,default=.6)
    a.add_argument("--model",default="Falconsai/nsfw_image_detection");a.add_argument("--output",type=Path,required=True)
    args=a.parse_args()
    if not args.video.is_file() or not re.fullmatch(r"(movie|ep):[A-Za-z0-9_-]{1,80}",args.key):a.error("local video and valid key required")
    if not (0.5<=args.fps<=5 and 0<=args.threshold<=1 and args.server_id>0 and args.version.strip()):a.error("invalid arguments")
    if not shutil.which("ffmpeg") or not shutil.which("ffprobe"):a.error("FFmpeg and ffprobe required")
    duration=duration_of(args.video)
    ranges=visual_candidates(args.video,duration,args.fps,args.threshold,args.model)
    words=args.keywords.read_text(encoding="utf-8").splitlines() if args.keywords else []
    ranges+=subtitle_candidates(args.srt,words,duration)
    data={"server_id":args.server_id,"key":args.key,"version":args.version,"duration_ms":duration,"ranges":sorted(ranges,key=lambda r:r["start_ms"]),"publish":False,"reviewed":False,"authorized":False}
    args.output.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding="utf-8")
    print(f"Draft candidates: {len(ranges)}. Review the entire episode; never publish automatically.")

if __name__=="__main__":main()
