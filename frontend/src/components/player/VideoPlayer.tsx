import React, { useEffect, useRef, useState } from 'react';
import Hls from 'hls.js';
import {
  Play,
  Pause,
  Volume2,
  VolumeX,
  Maximize,
  Minimize,
  RotateCcw,
  RotateCw,
  Subtitles,
  Settings,
  Tv,
  Sparkles,
  AlertCircle,
} from 'lucide-react';
import { Subtitle } from '../../types';
import { formatTimestamp } from '../../utils/format';

interface VideoPlayerProps {
  streamUrl?: string;
  posterUrl?: string;
  subtitles: Subtitle[];
  initialTimestamp?: number;
  theaterMode: boolean;
  onToggleTheater: () => void;
  autoNext?: boolean;
  onToggleAutoNext?: () => void;
  hasNextEpisode?: boolean;
  onEnded?: () => void;
  onProgress?: (currentSeconds: number, durationSeconds: number) => void;
  onPlaybackError?: () => void;
}

export const VideoPlayer: React.FC<VideoPlayerProps> = ({
  streamUrl,
  posterUrl,
  subtitles,
  initialTimestamp = 0,
  theaterMode,
  onToggleTheater,
  autoNext = true,
  onToggleAutoNext,
  hasNextEpisode = false,
  onEnded,
  onProgress,
  onPlaybackError,
}) => {
  const containerRef = useRef<HTMLDivElement>(null);
  const videoRef = useRef<HTMLVideoElement>(null);
  const hlsRef = useRef<Hls | null>(null);
  const lastSyncedRef = useRef<number>(0);

  const [playing, setPlaying] = useState(false);
  const [muted, setMuted] = useState(false);
  const [volume, setVolume] = useState(1);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [speed, setSpeed] = useState(1);
  const [qualityLevels, setQualityLevels] = useState<{ index: number; label: string }[]>([]);
  const [activeQuality, setActiveQuality] = useState<number>(-1);
  const [activeSubId, setActiveSubId] = useState<string | 'off'>(() => {
    const def = subtitles.find((s) => s.isDefault);
    return def ? def.id : subtitles[0]?.id || 'off';
  });
  const [subSize, setSubSize] = useState<'sm' | 'md' | 'lg'>('md');
  const [fullscreen, setFullscreen] = useState(false);
  const [menuOpen, setMenuOpen] = useState<'settings' | 'cc' | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [buffering, setBuffering] = useState(false);

  // Sync default subtitle when subtitles change
  useEffect(() => {
    const def = subtitles.find((s) => s.isDefault);
    setActiveSubId(def ? def.id : subtitles[0]?.id || 'off');
  }, [subtitles]);

  // Attach HLS or native MP4 stream preserving playback timestamp
  useEffect(() => {
    const video = videoRef.current;
    if (!video || !streamUrl) return;

    setErrorMsg(null);
    setBuffering(true);
    setQualityLevels([]);
    setActiveQuality(-1);

    const resumeAt = currentTime > 2 ? currentTime : initialTimestamp;

    if (hlsRef.current) {
      hlsRef.current.destroy();
      hlsRef.current = null;
    }

    const isHls = streamUrl.includes('.m3u8');

    const applySeekAndReady = () => {
      if (resumeAt > 0 && video.duration && resumeAt < video.duration - 2) {
        video.currentTime = resumeAt;
      }
      setBuffering(false);
    };

    if (isHls && Hls.isSupported()) {
      const hls = new Hls({ enableWorker: true });
      hlsRef.current = hls;
      hls.loadSource(streamUrl);
      hls.attachMedia(video);
      hls.on(Hls.Events.MANIFEST_PARSED, (_, data) => {
        const levels = data.levels.map((lvl, idx) => ({
          index: idx,
          label: lvl.height ? `${lvl.height}p` : `Level ${idx + 1}`,
        }));
        setQualityLevels(levels);
        applySeekAndReady();
      });
      hls.on(Hls.Events.ERROR, (_, data) => {
        if (data.fatal) {
          setBuffering(false);
          setErrorMsg('Không thể tải luồng phát HLS này. Vui lòng thử chuyển sang Server dự phòng khác hoặc Báo lỗi.');
          onPlaybackError?.();
        }
      });
    } else {
      video.src = streamUrl;
      video.addEventListener('loadedmetadata', applySeekAndReady, { once: true });
    }

    return () => {
      if (hlsRef.current) {
        hlsRef.current.destroy();
        hlsRef.current = null;
      }
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [streamUrl]);

  // Sync TextTrack visibility
  useEffect(() => {
    const video = videoRef.current;
    if (!video) return;
    for (let i = 0; i < video.textTracks.length; i++) {
      const track = video.textTracks[i];
      const matchingSub = subtitles[i];
      track.mode = matchingSub && matchingSub.id === activeSubId ? 'showing' : 'hidden';
    }
  }, [activeSubId, subtitles, streamUrl]);

  const togglePlay = () => {
    const v = videoRef.current;
    if (!v) return;
    if (v.paused) {
      v.play().catch(() => {});
    } else {
      v.pause();
    }
  };

  const seekBy = (delta: number) => {
    const v = videoRef.current;
    if (!v) return;
    v.currentTime = Math.max(0, Math.min(v.duration || 0, v.currentTime + delta));
  };

  const handleQualityChange = (idx: number) => {
    setActiveQuality(idx);
    if (hlsRef.current) {
      hlsRef.current.currentLevel = idx;
    }
    setMenuOpen(null);
  };

  const handleSpeedChange = (s: number) => {
    setSpeed(s);
    if (videoRef.current) videoRef.current.playbackRate = s;
    setMenuOpen(null);
  };

  const toggleFullscreen = () => {
    if (!containerRef.current) return;
    if (!document.fullscreenElement) {
      containerRef.current.requestFullscreen?.();
      setFullscreen(true);
    } else {
      document.exitFullscreen?.();
      setFullscreen(false);
    }
  };

  const handleCast = () => {
    const v = videoRef.current as (HTMLVideoElement & { remote?: { prompt: () => Promise<void> } }) | null;
    if (v?.remote?.prompt) {
      v.remote.prompt().catch(() => {});
    }
  };

  const progressPct = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;

  return (
    <div
      ref={containerRef}
      className={`relative w-full overflow-hidden rounded-2xl bg-black border border-[#2E3346] shadow-2xl group select-none ${
        theaterMode ? 'aspect-[21/9] max-h-[80vh]' : 'aspect-video'
      }`}
    >
      <video
        ref={videoRef}
        poster={posterUrl}
        crossOrigin="anonymous"
        playsInline
        onClick={togglePlay}
        onPlay={() => setPlaying(true)}
        onPause={() => setPlaying(false)}
        onWaiting={() => setBuffering(true)}
        onPlaying={() => setBuffering(false)}
        onTimeUpdate={(e) => {
          const v = e.currentTarget;
          setCurrentTime(v.currentTime);
          setDuration(v.duration || 0);
          const now = Date.now();
          if (onProgress && v.duration > 0 && now - lastSyncedRef.current > 12_000) {
            lastSyncedRef.current = now;
            onProgress(Math.floor(v.currentTime), Math.floor(v.duration));
          }
        }}
        onEnded={() => {
          setPlaying(false);
          if (onProgress && duration > 0) {
            onProgress(Math.floor(duration), Math.floor(duration));
          }
          if (autoNext && hasNextEpisode && onEnded) {
            onEnded();
          }
        }}
        onError={() => {
          setBuffering(false);
          setErrorMsg('Nguồn phát gặp sự cố hoặc kết nối bị gián đoạn. Hãy chọn Server khác hoặc bấm Báo lỗi.');
        }}
        className={`h-full w-full object-contain cursor-pointer ${
          subSize === 'sm' ? 'text-sm' : subSize === 'lg' ? 'text-xl' : 'text-base'
        }`}
      >
        {subtitles.map((sub) => (
          <track
            key={sub.id}
            kind="subtitles"
            label={sub.languageLabel}
            src={sub.fileUrl}
            srcLang={sub.languageLabel.toLowerCase().includes('việt') ? 'vi' : 'en'}
            default={sub.id === activeSubId}
          />
        ))}
      </video>

      {/* Buffering Spinner */}
      {buffering && !errorMsg && (
        <div className="pointer-events-none absolute inset-0 flex items-center justify-center bg-black/30">
          <div className="h-12 w-12 animate-spin rounded-full border-4 border-[#F5C542]/25 border-t-[#F5C542]" />
        </div>
      )}

      {/* Center Big Play Button when paused */}
      {!playing && !errorMsg && !buffering && (
        <button
          onClick={togglePlay}
          className="absolute inset-0 flex items-center justify-center bg-black/25 transition cursor-pointer"
          aria-label="Phát video"
        >
          <div className="flex h-16 w-16 items-center justify-center rounded-full bg-[#F5C542] text-[#191B24] shadow-2xl hover:scale-110 transition">
            <Play className="w-7 h-7 fill-[#191B24] ml-1" />
          </div>
        </button>
      )}

      {/* Error Recovery Overlay */}
      {errorMsg && (
        <div className="absolute inset-0 flex flex-col items-center justify-center bg-[#191B24]/95 p-6 text-center">
          <AlertCircle className="w-12 h-12 text-[#EF4444] mb-3" />
          <h3 className="text-base font-bold text-white">Không thể phát luồng video hiện tại</h3>
          <p className="text-sm text-[#9CA3AF] max-w-md mt-1">{errorMsg}</p>
        </div>
      )}

      {/* Bottom Controls Overlay */}
      <div className="absolute bottom-0 left-0 right-0 bg-gradient-to-t from-black/95 via-black/70 to-transparent px-4 pb-3 pt-10 opacity-100 sm:opacity-0 sm:group-hover:opacity-100 transition-opacity duration-200">
        {/* Timeline Scrubber */}
        <div className="relative mb-2.5 flex items-center">
          <input
            type="range"
            min={0}
            max={duration || 100}
            value={currentTime}
            onChange={(e) => {
              const val = Number(e.target.value);
              if (videoRef.current) videoRef.current.currentTime = val;
              setCurrentTime(val);
            }}
            className="w-full h-1.5 rounded-full accent-[#F5C542] cursor-pointer"
            style={{
              background: `linear-gradient(to right, #F5C542 ${progressPct}%, rgba(255,255,255,0.22) ${progressPct}%)`,
            }}
          />
        </div>

        <div className="flex items-center justify-between gap-2 text-white">
          <div className="flex items-center gap-2 sm:gap-3">
            <button onClick={togglePlay} className="hover:text-[#F5C542] transition cursor-pointer" title="Phát / Tạm dừng">
              {playing ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5" />}
            </button>
            <button onClick={() => seekBy(-10)} className="hover:text-[#F5C542] transition cursor-pointer" title="Lùi 10 giây">
              <RotateCcw className="w-4 h-4" />
            </button>
            <button onClick={() => seekBy(10)} className="hover:text-[#F5C542] transition cursor-pointer" title="Tua nhanh 10 giây">
              <RotateCw className="w-4 h-4" />
            </button>

            {/* Volume */}
            <div className="flex items-center gap-1.5">
              <button
                onClick={() => {
                  const next = !muted;
                  setMuted(next);
                  if (videoRef.current) videoRef.current.muted = next;
                }}
                className="hover:text-[#F5C542] transition cursor-pointer"
              >
                {muted || volume === 0 ? <VolumeX className="w-4 h-4" /> : <Volume2 className="w-4 h-4" />}
              </button>
              <input
                type="range"
                min={0}
                max={1}
                step={0.05}
                value={muted ? 0 : volume}
                onChange={(e) => {
                  const val = Number(e.target.value);
                  setVolume(val);
                  setMuted(val === 0);
                  if (videoRef.current) {
                    videoRef.current.volume = val;
                    videoRef.current.muted = val === 0;
                  }
                }}
                className="hidden sm:block w-16 h-1 accent-[#F5C542] cursor-pointer"
              />
            </div>

            <span className="text-xs font-mono text-[#D1D5DB]">
              {formatTimestamp(currentTime)} / {formatTimestamp(duration)}
            </span>
          </div>

          <div className="flex items-center gap-2 sm:gap-3 relative">
            {/* Auto-Next Toggle */}
            {hasNextEpisode && onToggleAutoNext && (
              <button
                onClick={onToggleAutoNext}
                className={`hidden md:flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-semibold border transition cursor-pointer ${
                  autoNext
                    ? 'border-[#F5C542] bg-[#F5C542]/20 text-[#F5C542]'
                    : 'border-white/20 text-[#9CA3AF]'
                }`}
              >
                <Sparkles className="w-3 h-3" /> Tự chuyển tập
              </button>
            )}

            {/* CC / Subtitle Menu */}
            <div className="relative">
              <button
                onClick={() => setMenuOpen(menuOpen === 'cc' ? null : 'cc')}
                className={`hover:text-[#F5C542] transition cursor-pointer ${activeSubId !== 'off' ? 'text-[#F5C542]' : ''}`}
                title="Phụ đề (CC)"
              >
                <Subtitles className="w-5 h-5" />
              </button>
              {menuOpen === 'cc' && (
                <div className="absolute bottom-9 right-0 w-48 rounded-xl bg-[#202330] border border-[#2E3346] p-2 shadow-2xl z-30 text-xs">
                  <p className="px-2 py-1 text-[11px] font-semibold text-[#9CA3AF] uppercase">Phụ đề</p>
                  <button
                    onClick={() => { setActiveSubId('off'); setMenuOpen(null); }}
                    className={`w-full text-left px-2.5 py-1.5 rounded-lg ${activeSubId === 'off' ? 'bg-[#F5C542]/15 text-[#F5C542] font-semibold' : 'text-[#D1D5DB] hover:bg-[#272B3B]'}`}
                  >
                    Tắt phụ đề
                  </button>
                  {subtitles.map((sub) => (
                    <button
                      key={sub.id}
                      onClick={() => { setActiveSubId(sub.id); setMenuOpen(null); }}
                      className={`w-full text-left px-2.5 py-1.5 rounded-lg ${activeSubId === sub.id ? 'bg-[#F5C542]/15 text-[#F5C542] font-semibold' : 'text-[#D1D5DB] hover:bg-[#272B3B]'}`}
                    >
                      {sub.languageLabel} ({sub.format})
                    </button>
                  ))}
                  <div className="border-t border-[#2E3346] mt-1.5 pt-1.5 flex items-center justify-between px-2">
                    <span className="text-[#9CA3AF]">Cỡ chữ:</span>
                    <div className="flex gap-1">
                      {(['sm', 'md', 'lg'] as const).map((sz) => (
                        <button
                          key={sz}
                          onClick={() => setSubSize(sz)}
                          className={`px-1.5 py-0.5 rounded ${subSize === sz ? 'bg-[#F5C542] text-[#191B24] font-bold' : 'bg-[#272B3B]'}`}
                        >
                          {sz.toUpperCase()}
                        </button>
                      ))}
                    </div>
                  </div>
                </div>
              )}
            </div>

            {/* Quality & Speed Menu */}
            <div className="relative">
              <button
                onClick={() => setMenuOpen(menuOpen === 'settings' ? null : 'settings')}
                className="hover:text-[#F5C542] transition cursor-pointer"
                title="Chất lượng & Tốc độ"
              >
                <Settings className="w-5 h-5" />
              </button>
              {menuOpen === 'settings' && (
                <div className="absolute bottom-9 right-0 w-52 rounded-xl bg-[#202330] border border-[#2E3346] p-2.5 shadow-2xl z-30 text-xs space-y-2.5">
                  <div>
                    <p className="text-[11px] font-semibold text-[#9CA3AF] uppercase mb-1">Tốc độ phát</p>
                    <div className="grid grid-cols-4 gap-1">
                      {[0.5, 0.75, 1, 1.25, 1.5, 1.75, 2].map((s) => (
                        <button
                          key={s}
                          onClick={() => handleSpeedChange(s)}
                          className={`py-1 rounded-lg ${speed === s ? 'bg-[#F5C542] text-[#191B24] font-bold' : 'bg-[#272B3B] text-[#D1D5DB] hover:bg-[#31364A]'}`}
                        >
                          {s}x
                        </button>
                      ))}
                    </div>
                  </div>

                  {qualityLevels.length > 0 && (
                    <div className="border-t border-[#2E3346] pt-2">
                      <p className="text-[11px] font-semibold text-[#9CA3AF] uppercase mb-1">Độ phân giải HLS</p>
                      <button
                        onClick={() => handleQualityChange(-1)}
                        className={`w-full text-left px-2 py-1 rounded ${activeQuality === -1 ? 'bg-[#F5C542]/15 text-[#F5C542] font-semibold' : 'hover:bg-[#272B3B]'}`}
                      >
                        Tự động (Auto)
                      </button>
                      {qualityLevels.map((q) => (
                        <button
                          key={q.index}
                          onClick={() => handleQualityChange(q.index)}
                          className={`w-full text-left px-2 py-1 rounded ${activeQuality === q.index ? 'bg-[#F5C542]/15 text-[#F5C542] font-semibold' : 'hover:bg-[#272B3B]'}`}
                        >
                          {q.label}
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              )}
            </div>

            {/* Cast / AirPlay */}
            <button onClick={handleCast} className="hidden sm:block hover:text-[#F5C542] transition cursor-pointer" title="Truyền lên TV (Cast)">
              <Tv className="w-4 h-4" />
            </button>

            {/* Theater Mode */}
            <button
              onClick={onToggleTheater}
              className={`hidden sm:block text-xs font-semibold px-2 py-1 rounded border transition cursor-pointer ${
                theaterMode ? 'border-[#F5C542] text-[#F5C542]' : 'border-white/25 text-[#D1D5DB] hover:border-[#F5C542]'
              }`}
              title="Chế độ rạp chiếu"
            >
              Rạp
            </button>

            {/* Fullscreen */}
            <button onClick={toggleFullscreen} className="hover:text-[#F5C542] transition cursor-pointer" title="Toàn màn hình">
              {fullscreen ? <Minimize className="w-5 h-5" /> : <Maximize className="w-5 h-5" />}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
