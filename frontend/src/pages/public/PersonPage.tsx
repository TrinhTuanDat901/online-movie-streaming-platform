import React from 'react';
import { useParams, Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Globe, Calendar, Film } from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { MovieCard } from '../../components/movie/MovieCard';

export const PersonPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();

  const { data, isLoading, isError } = useQuery({
    queryKey: ['person', id],
    queryFn: () => catalogService.getPersonFilmography(id!),
    enabled: !!id,
  });

  if (isLoading) return <div className="py-24 text-center text-sm text-[#9CA3AF]">Đang tải hồ sơ nghệ sĩ...</div>;
  if (isError || !data) {
    return (
      <div className="py-24 text-center space-y-3">
        <h2 className="text-xl font-bold text-white">Không tìm thấy hồ sơ nghệ sĩ</h2>
        <Link to="/phimhay" className="text-sm text-[#F5C542] hover:underline">Quay về trang chủ</Link>
      </div>
    );
  }

  const { person, credits } = data;

  return (
    <div className="mx-auto max-w-[1440px] px-4 lg:px-8 py-8 space-y-8">
      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-6 sm:p-8 flex flex-col sm:flex-row items-center sm:items-start gap-6">
        <img
          src={person.portraitUrl || '/seed-media/saigon-noir.jpg'}
          alt={person.fullName}
          className="w-36 h-36 rounded-full object-cover border-4 border-[#2E3346] shrink-0"
        />
        <div className="space-y-3 text-center sm:text-left">
          <div>
            <span className="inline-block rounded-full bg-[#F5C542]/15 text-[#F5C542] px-3 py-0.5 text-xs font-bold mb-2">
              {person.roleType === 'ACTOR' ? 'Diễn viên' : person.roleType === 'DIRECTOR' ? 'Đạo diễn' : 'Diễn viên & Đạo diễn'}
            </span>
            <h1 className="text-3xl font-extrabold text-white">{person.fullName}</h1>
            {person.originalName && <p className="text-sm text-[#9CA3AF] mt-0.5">{person.originalName}</p>}
          </div>

          <div className="flex flex-wrap justify-center sm:justify-start gap-4 text-xs text-[#D1D5DB]">
            {person.nationality && (
              <span className="flex items-center gap-1.5">
                <Globe className="w-4 h-4 text-[#F5C542]" /> {person.nationality}
              </span>
            )}
            {person.birthDate && (
              <span className="flex items-center gap-1.5">
                <Calendar className="w-4 h-4 text-[#F5C542]" /> {person.birthDate}
              </span>
            )}
            <span className="flex items-center gap-1.5">
              <Film className="w-4 h-4 text-[#F5C542]" /> {credits.length} tác phẩm
            </span>
          </div>

          {person.biography && <p className="text-sm text-[#D1D5DB] max-w-3xl leading-relaxed">{person.biography}</p>}
        </div>
      </div>

      <section className="space-y-4">
        <h2 className="text-xl font-bold text-white">Các phim đã tham gia</h2>
        <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6 gap-4">
          {credits.map((item) => (
            <div key={`${item.film.id}-${item.role}`} className="space-y-1.5">
              <MovieCard film={item.film} />
              <p className="text-xs text-[#9CA3AF] px-1 truncate">
                {item.role === 'DIRECTOR' ? 'Đạo diễn' : item.characterName ? `Vai: ${item.characterName}` : 'Diễn viên'}
              </p>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
};
