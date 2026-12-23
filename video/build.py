"""Builds <name>-final.mp4 from <name>.mp4 and an edit list <name>.edl.

EDL line:  start end speed [| narration]   (seconds in the source video, '#' starts a comment)
           after a segment: highlight x y w h from to | trim (cut breath noise around the voice) | tail seconds (silence after the voice) | rate +15% (edge-tts voice speed; ElevenLabs: factor like 0.85)
           title rows may mark words with *asterisks*: drawn bold, coloured and underlined
Usage:     python build.py spec-and-tests        (English, reads spec-and-tests/spec-and-tests.en.edl and spec-and-tests/spec-and-tests.mp4)
           python build.py spec-and-tests de     (German, reads spec-and-tests/spec-and-tests.de.edl, same source video)
           Every clip lives in its own folder named like the clip; the TTS cache work/ is shared.
"""
import asyncio
import glob
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tkinter
import tkinter.font
import urllib.error
import urllib.request

import edge_tts

ELEVENLABS_PREFIX = "elevenlabs:"
ELEVENLABS_MODEL = "eleven_multilingual_v2"
ELEVENLABS_KEY_FILE = os.path.join(os.path.expanduser("~"), ".elevenlabs-key")
VOICES = {"en": "en-US-AriaNeural", "de": ELEVENLABS_PREFIX + "EXAVITQu4vr4xnSDxMaL"}
DEFAULT_LANGUAGE = "en"
FPS = 25
NARRATION_TAIL = 0.4
TRIM_START_THRESHOLD = "-26dB"
TRIM_END_THRESHOLD = "-33dB"
TRIM_START_KEEP = 0.03
TRIM_END_KEEP = 0.05
FONT = "C\\:/Windows/Fonts/arial.ttf"
FONT_BOLD = "C\\:/Windows/Fonts/arialbd.ttf"
TITLE_ACCENT = "0xffd166"
UNDERLINE_THICKNESS = 5
UNDERLINE_GAP = 7
EMPHASIS_BLOCK_SHIFT = -40
EMPHASIS_CONNECTOR_SHIFT = 22
SUBTITLE_STYLE = "FontName=Arial,FontSize=10,Outline=1,MarginV=6"
SUBTITLE_BAR_HEIGHT = 90
HIGHLIGHT_COLOR = "red@0.9"
HIGHLIGHT_THICKNESS = 4
HIGHLIGHT_PERIOD = 0.6
WORK_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "work")
SPOKEN_VARIANT = re.compile(r"\{([^|}]*)\|([^}]*)\}")
EMPHASIS_MARK = re.compile(r"\*([^*]+)\*")
CUE_BREAK = "//"
SHOW_SPEED_BADGE = False
EMPHASIS_PROSODY = {"rate": "-20%", "pitch": "+6Hz", "volume": "+15%"}


class Segment:
    def __init__(self, start, end, speed, narration, title_lines=None):
        self.start = start
        self.end = end
        self.speed = speed
        self.narration = narration
        self.title_lines = title_lines
        self.highlights = []
        self.tail = NARRATION_TAIL
        self.rate = None
        self.trim = False
        self.audio_file = None
        self.audio_duration = 0.0
        self.offset = 0.0

    def sped_duration(self):
        return (self.end - self.start) / self.speed

    def shown_text(self):
        return EMPHASIS_MARK.sub(r"\1", SPOKEN_VARIANT.sub(r"\1", self.narration))

    def spoken_text(self):
        return SPOKEN_VARIANT.sub(r"\2", self.narration).replace(CUE_BREAK, " ")

    def length(self):
        if self.audio_file is None:
            return self.sped_duration()
        return max(self.sped_duration(), self.audio_duration + self.tail)

    def padding(self):
        return self.length() - self.sped_duration()


def find_tool(name):
    found = shutil.which(name)
    if found:
        return found
    pattern = os.path.join(os.environ["LOCALAPPDATA"], "Microsoft", "WinGet", "Packages", "Gyan.FFmpeg*", "*", "bin", name + ".exe")
    matches = glob.glob(pattern)
    if not matches:
        sys.exit(name + " not found")
    return matches[0]


FFMPEG = find_tool("ffmpeg")
FFPROBE = find_tool("ffprobe")


def parse_edl(path):
    segments = []
    bar_height = SUBTITLE_BAR_HEIGHT
    with open(path, encoding="utf-8") as edl:
        for raw in edl:
            line = raw.split("#", 1)[0].strip()
            if not line:
                continue
            head, _, narration = line.partition("|")
            if head.startswith("bar "):
                bar_height = int(head[len("bar "):])
            elif head.startswith("tail "):
                segments[-1].tail = float(head.split()[1])
            elif head.strip() == "trim":
                segments[-1].trim = True
            elif head.startswith("rate "):
                segments[-1].rate = head.split()[1]
            elif head.startswith("highlight "):
                segments[-1].highlights.append(tuple(float(part) for part in head.split()[1:]))
            elif head.startswith("title "):
                title_lines = [text.strip() for text in head[len("title "):].split("/")]
                segments.append(Segment(0, 0, 1, narration.strip(), title_lines))
            else:
                start, end, speed = (float(part) for part in head.split())
                segments.append(Segment(start, end, speed, narration.strip()))
    return segments, bar_height


def video_size(path):
    output = subprocess.run(
        [FFPROBE, "-v", "error", "-select_streams", "v:0", "-show_entries", "stream=width,height", "-of", "csv=p=0", path],
        capture_output=True, text=True, check=True).stdout
    width, height = output.strip().split(",")
    return int(width), int(height)


def media_duration(path):
    output = subprocess.run(
        [FFPROBE, "-v", "error", "-show_entries", "format=duration", "-of", "default=nw=1:nk=1", path],
        capture_output=True, text=True, check=True).stdout
    return float(output)


def elevenlabs_payload(text, speed):
    payload = {"text": text, "model_id": ELEVENLABS_MODEL}
    if speed:
        payload["voice_settings"] = {"stability": 0.5, "similarity_boost": 0.75, "style": 0.0,
                                     "use_speaker_boost": True, "speed": float(speed)}
    return payload


def save_elevenlabs(text, voice_id, path, speed=None):
    with open(ELEVENLABS_KEY_FILE, encoding="utf-8") as key_file:
        api_key = key_file.read().strip()
    request = urllib.request.Request(
        "https://api.elevenlabs.io/v1/text-to-speech/%s?output_format=mp3_44100_128" % voice_id,
        data=json.dumps(elevenlabs_payload(text, speed)).encode("utf-8"),
        headers={"xi-api-key": api_key, "Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(request) as response:
            audio = response.read()
    except urllib.error.HTTPError as error:
        sys.exit("ElevenLabs error %d: %s" % (error.code, error.read().decode("utf-8")[:300]))
    with open(path, "wb") as audio_file:
        audio_file.write(audio)


def concat_audio(part_paths, path):
    list_path = path + ".txt"
    with open(list_path, "w", encoding="utf-8") as list_file:
        for part_path in part_paths:
            list_file.write("file '%s'\n" % os.path.abspath(part_path).replace("\\", "/"))
    subprocess.run([FFMPEG, "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", list_path,
                    "-c:a", "libmp3lame", "-q:a", "2", path], check=True)
    for part_path in part_paths:
        os.remove(part_path)
    os.remove(list_path)


def save_edge(text, voice, path, rate=None):
    base = {"rate": rate} if rate else {}
    pieces = EMPHASIS_MARK.split(text)
    if len(pieces) == 1:
        asyncio.run(edge_tts.Communicate(text, voice, **base).save(path))
        return
    part_paths = []
    for index, piece in enumerate(pieces):
        if not piece.strip():
            continue
        part_path = "%s.part%d.mp3" % (path, index)
        options = EMPHASIS_PROSODY if index % 2 == 1 else base
        asyncio.run(edge_tts.Communicate(piece.strip(), voice, **options).save(part_path))
        part_paths.append(part_path)
    concat_audio(part_paths, path)


def synthesize(text, voice, rate=None):
    key = hashlib.sha1((voice + text + (rate or "")).encode("utf-8")).hexdigest()[:12]
    path = os.path.join(WORK_DIR, key + ".mp3")
    if os.path.exists(path):
        return path
    if voice.startswith(ELEVENLABS_PREFIX):
        save_elevenlabs(EMPHASIS_MARK.sub(r"\1", text), voice[len(ELEVENLABS_PREFIX):], path, rate)
    else:
        save_edge(text, voice, path, rate)
    return path


def trim_noise(audio_path):
    trimmed_path = audio_path[:-len(".mp3")] + ".trim.mp3"
    start = "silenceremove=start_periods=1:start_threshold=%s:start_silence=%g" % (TRIM_START_THRESHOLD, TRIM_START_KEEP)
    end = "silenceremove=start_periods=1:start_threshold=%s:start_silence=%g" % (TRIM_END_THRESHOLD, TRIM_END_KEEP)
    subprocess.run([FFMPEG, "-v", "error", "-y", "-i", audio_path, "-af", "%s,afade=t=in:d=0.01,areverse,%s,afade=t=in:d=0.03,areverse" % (start, end),
                    "-c:a", "libmp3lame", "-q:a", "2", trimmed_path], check=True)
    return trimmed_path


def attach_narration(segments, voice):
    os.makedirs(WORK_DIR, exist_ok=True)
    for segment in segments:
        if segment.narration:
            segment.audio_file = synthesize(segment.spoken_text(), voice, segment.rate)
            if segment.trim:
                segment.audio_file = trim_noise(segment.audio_file)
            segment.audio_duration = media_duration(segment.audio_file)


def assign_offsets(segments):
    offset = 0.0
    for segment in segments:
        segment.offset = offset
        offset += segment.length()
    return offset


TITLE_BACKGROUND = "0x14202b"
TITLE_SIZES = (64, 34)
TITLE_COLORS = ("white", "0xb8c4d0")


def drawtext_escape(text):
    return text.replace("\\", "\\\\").replace(":", "\\:").replace("'", "")


def measure_text(text, pixel_size, bold):
    root = tkinter.Tk()
    root.withdraw()
    font = tkinter.font.Font(root=root, family="Arial", size=-pixel_size, weight="bold" if bold else "normal")
    width = font.measure(text)
    root.destroy()
    return width


def measure_ascent(pixel_size):
    root = tkinter.Tk()
    root.withdraw()
    ascent = tkinter.font.Font(root=root, family="Arial", size=-pixel_size).metrics("ascent")
    root.destroy()
    return ascent


def plain_row(text, y, pixel_size, color):
    return ["drawtext=fontfile='%s':text='%s':x=(w-tw)/2:y=%s:fontsize=%d:fontcolor=%s"
            % (FONT, drawtext_escape(text), y, pixel_size, color)]


def emphasized_row(text, row, width, pixel_size, color):
    baseline = measure_ascent(pixel_size)
    text_y = "(h/2)-%d+%d+%d-ascent" % (TITLE_SIZES[0], row * 90 + EMPHASIS_BLOCK_SHIFT, baseline)
    box_y = "(ih/2)-%d+%d+%d+%d" % (TITLE_SIZES[0], row * 90 + EMPHASIS_BLOCK_SHIFT, baseline, UNDERLINE_GAP)
    pieces = EMPHASIS_MARK.split(text)
    advances = [measure_text(piece, pixel_size, index % 2 == 1) for index, piece in enumerate(pieces)]
    space = measure_text(" ", pixel_size, False)
    x = (width - sum(advances)) / 2
    filters = []
    for index, piece in enumerate(pieces):
        emphasized = index % 2 == 1
        word = piece.strip(" ")
        word_x = x + (len(piece) - len(piece.lstrip(" "))) * space
        if word:
            filters.append(
                "drawtext=fontfile='%s':text='%s':x=%d:y=%s:fontsize=%d:fontcolor=%s"
                % (FONT_BOLD if emphasized else FONT, drawtext_escape(word), word_x, text_y, pixel_size,
                   TITLE_ACCENT if emphasized else color))
        if emphasized:
            filters.append("drawbox=x=%d:y=%s:w=%d:h=%d:color=%s:t=fill"
                           % (word_x, box_y, measure_text(word, pixel_size, True), UNDERLINE_THICKNESS, TITLE_ACCENT))
        x += advances[index]
    return filters


def title_chain(index, segment, size):
    width, height = size
    filters = ["color=c=%s:s=%dx%d:r=%d:d=%.3f" % (TITLE_BACKGROUND, width, height, FPS, segment.length())]
    has_emphasis = any(EMPHASIS_MARK.search(line) for line in segment.title_lines)
    for row, text in enumerate(segment.title_lines):
        shift = EMPHASIS_BLOCK_SHIFT + EMPHASIS_CONNECTOR_SHIFT if has_emphasis and not EMPHASIS_MARK.search(text) else 0
        y = "(h/2)-%d+%d" % (TITLE_SIZES[0], row * 90 + shift)
        pixel_size = TITLE_SIZES[0] if EMPHASIS_MARK.search(text) else TITLE_SIZES[min(row, 1)]
        color = TITLE_COLORS[0] if pixel_size == TITLE_SIZES[0] else TITLE_COLORS[1]
        if EMPHASIS_MARK.search(text):
            filters.extend(emphasized_row(text, row, width, pixel_size, color))
        else:
            filters.extend(plain_row(text, y, pixel_size, color))
    return "%s[v%d]" % (",".join(filters), index)


def highlight_filter(highlight):
    x, y, width, height, start, end = highlight
    enable = "between(t,%g,%g)*lt(mod(t-%g,%g),%g)" % (start, end, start, HIGHLIGHT_PERIOD, HIGHLIGHT_PERIOD * 0.65)
    return "drawbox=x=%d:y=%d:w=%d:h=%d:color=%s:t=%d:enable='%s'" % (
        x, y, width, height, HIGHLIGHT_COLOR, HIGHLIGHT_THICKNESS, enable)


def video_chain(index, segment, size):
    if segment.title_lines:
        return title_chain(index, segment, size)
    filters = [
        "trim=start=%s:end=%s" % (segment.start, segment.end),
        "setpts=(PTS-STARTPTS)/%s" % segment.speed,
        "fps=%d" % FPS,
    ]
    if SHOW_SPEED_BADGE and segment.speed > 1:
        label = "%gx" % segment.speed
        filters.append(
            "drawtext=fontfile='%s':text='%s':x=w-tw-20:y=20:fontsize=40:fontcolor=yellow:box=1:boxcolor=black@0.6:boxborderw=8"
            % (FONT, label))
    if segment.padding() > 0:
        filters.append("tpad=stop_mode=clone:stop_duration=%.3f" % segment.padding())
    filters.extend(highlight_filter(h) for h in segment.highlights)
    return "[0:v]%s[v%d]" % (",".join(filters), index)


def build_filter_script(segments, narrated, srt_name, size, bar_height):
    parts = [video_chain(i, s, size) for i, s in enumerate(segments)]
    joined = "".join("[v%d]" % i for i in range(len(segments)))
    parts.append("%sconcat=n=%d:v=1:a=0[vc]" % (joined, len(segments)))
    if bar_height > 0:
        parts.append("[vc]pad=iw:ih+%d:0:0:color=black[vp]" % bar_height)
    else:
        parts.append("[vc]null[vp]")
    parts.append("[vp]subtitles=%s:force_style='%s'[vout]" % (srt_name, SUBTITLE_STYLE))
    for input_index, segment in enumerate(narrated, start=1):
        delay = int(segment.offset * 1000)
        parts.append("[%d:a]adelay=%d|%d[a%d]" % (input_index, delay, delay, input_index))
    mixed = "".join("[a%d]" % i for i in range(1, len(narrated) + 1))
    parts.append("%samix=inputs=%d:normalize=0[aout]" % (mixed, len(narrated)))
    return ";\n".join(parts)


def srt_time(seconds):
    millis = int(round(seconds * 1000))
    return "%02d:%02d:%02d,%03d" % (millis // 3600000, millis // 60000 % 60, millis // 1000 % 60, millis % 1000)


def subtitle_cues(segment):
    sentences = re.split(r"(?<=[.!?])\s+|\s*" + re.escape(CUE_BREAK) + r"\s*", segment.shown_text())
    total_chars = sum(len(sentence) for sentence in sentences)
    cursor = segment.offset
    cues = []
    for sentence in sentences:
        duration = segment.audio_duration * len(sentence) / total_chars
        cues.append((cursor, cursor + duration, sentence))
        cursor += duration
    return cues


def write_srt(segments, path):
    cues = [cue for s in segments if s.narration for cue in subtitle_cues(s)]
    with open(path, "w", encoding="utf-8") as srt:
        for number, (start, end, text) in enumerate(cues, start=1):
            srt.write("%d\n%s --> %s\n%s\n\n" % (number, srt_time(start), srt_time(end), text))


def render(name, variant, segments, total, bar_height):
    narrated = [s for s in segments if s.audio_file]
    filter_path = os.path.join(WORK_DIR, variant + ".filter")
    with open(filter_path, "w", encoding="utf-8") as script:
        script.write(build_filter_script(segments, narrated, variant + ".srt", video_size(name + ".mp4"), bar_height))
    command = [FFMPEG, "-y", "-v", "error", "-i", name + ".mp4"]
    for segment in narrated:
        command += ["-i", segment.audio_file]
    command += ["-/filter_complex", filter_path, "-map", "[vout]", "-map", "[aout]",
                "-c:v", "libx264", "-crf", "20", "-pix_fmt", "yuv420p", "-c:a", "aac",
                "-t", "%.3f" % total, variant + "-final.mp4"]
    subprocess.run(command, check=True)


def print_plan(segments):
    for segment in segments:
        source = "title" if segment.title_lines else "%7.1f-%-7.1f %gx" % (segment.start, segment.end, segment.speed)
        print("%s  len %5.1f  %s" % (srt_time(segment.offset)[3:8], segment.length(), source))


def main():
    name = os.path.basename(os.path.normpath(sys.argv[1]))
    os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), name))
    language = sys.argv[2] if len(sys.argv) > 2 else DEFAULT_LANGUAGE
    variant = name + "." + language
    segments, bar_height = parse_edl(variant + ".edl")
    attach_narration(segments, VOICES[language])
    total = assign_offsets(segments)
    print_plan(segments)
    write_srt(segments, variant + ".srt")
    render(name, variant, segments, total, bar_height)
    print("%s-final.mp4: %.1f s (source %.1f s)" % (variant, total, media_duration(name + ".mp4")))


main()
