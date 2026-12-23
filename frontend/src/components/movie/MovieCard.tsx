import React from 'react';
import { Link } from 'react-router-dom';
import { Play } from 'lucide-react';
import { FilmSummary } from '../../types';
import { formatAudioVersion } from '../../utils/format';

interface MovieCardProps {
  film: FilmSummary;
}

export const MovieCard: React.FC<MovieCardProps> = ({ film }) => {
  return (
    <Link
      to={`/phim/${film.slug}`}
      className="group flex flex-col rounded-xl bg-[#202330] border border-[#2E3346]/70 hover:border-[#F5C542]/60 overflow-hidden transition-all duration-300 hover:-translate-y-1 shadow-lg"
    >
      <div className="relative aspect-[2/3] w-full overflow-hidden bg-[#14161E]">
        <img
          src={film.posterUrl || '/seed-media/saigon-noir.jpg'}
          alt={film.viTitle}
          loading="lazy"
          className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
        />

        {/* Audio version pills bottom-left */}
        {film.audioVersions && film.audioVersions.length > 0 && (
          <div className="absolute bottom-2 left-2 right-2 flex flex-wrap gap-1">
            {film.audioVersions.slice(0, 2).map((v) => (
              <span
                key={v}
                className="rounded bg-[#38BDF8]/20 backdrop-blur-md border border-[#38BDF8]/40 px-1.5 py-0.5 text-[10px] font-medium text-[#38BDF8]"
              >
                {formatAudioVersion(v)}
              </span>
            ))}
          </div>
        )}

        {/* Hover play overlay */}
        <div className="absolute inset-0 bg-[#191B24]/55 opacity-0 group-hover:opacity-100 transition-opacity duration-300 flex items-center justify-center">
          <div className="flex h-12 w-12 items-center justify-center rounded-full bg-[#F5C542] text-[#191B24] shadow-xl scale-90 group-hover:scale-100 transition-transform">
            <Play className="w-5 h-5 fill-[#191B24] ml-0.5" />
          </div>
        </div>
      </div>

      <div className="p-3 flex flex-col gap-0.5 flex-1">
        <h3 className="text-sm font-semibold text-white group-hover:text-[#F5C542] transition line-clamp-1">
          {film.viTitle}
        </h3>
        <p className="text-xs text-[#9CA3AF] line-clamp-1">
          {film.originalTitle || (film.releaseYear ? `${film.releaseYear}` : 'Phim Bụi')}
        </p>
      </div>
    </Link>
  );
};
