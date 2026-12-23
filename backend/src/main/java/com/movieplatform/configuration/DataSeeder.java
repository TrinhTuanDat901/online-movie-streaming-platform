package com.movieplatform.configuration;

import com.movieplatform.entity.*;
import com.movieplatform.enums.*;
import com.movieplatform.repository.*;
import com.movieplatform.service.impl.FilmQueryServiceImpl;
import com.movieplatform.service.impl.KeycloakIdentityServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final SystemSettingRepository settingRepo;
    private final UserRepository userRepo;
    private final GenreRepository genreRepo;
    private final CountryRepository countryRepo;
    private final TopicRepository topicRepo;
    private final PersonRepository personRepo;
    private final FilmRepository filmRepo;
    private final FilmCreditRepository creditRepo;
    private final SeasonRepository seasonRepo;
    private final EpisodeRepository episodeRepo;
    private final StreamingSourceRepository sourceRepo;
    private final SubtitleRepository subtitleRepo;
    private final HomepageBannerRepository bannerRepo;
    private final FavoriteRepository favoriteRepo;
    private final WatchlistRepository watchlistRepo;
    private final WatchlistItemRepository watchlistItemRepo;
    private final WatchHistoryRepository watchHistoryRepo;
    private final CommentRepository commentRepo;
    private final RatingRepository ratingRepo;
    private final IssueReportRepository issueRepo;
    private final AuditLogRepository auditRepo;
    private final KeycloakIdentityServiceImpl identityService;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.storage.local-dir:./uploads}")
    private String localDir;

    @Value("${app.storage.public-base-url:http://localhost:8080/uploads}")
    private String publicBaseUrl;

    // Reliable Creative Commons / Blender Foundation open test streams (HLS + MP4)
    private static final String HLS_BIG_BUCK = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8";
    private static final String HLS_TEARS = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8";
    private static final String MP4_SINTEL = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4";
    private static final String MP4_TEARS = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4";
    private static final String MP4_BIG_BUCK = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4";
    private static final String MP4_ELEPHANT = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4";

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        seedLocalDemoSubtitles();
        seedSystemSettings();
        seedLocalAuthCredentials();

        if (!seedEnabled) {
            return;
        }
        if (filmRepo.count() > 0) {
            migrateExistingAgeRatingsAndTopUpCatalog();
            return;
        }
        log.info("Seeding Phim Bụi catalog, users, streams, subtitles, and operational data...");

        // 1. Seed Users (aligned with Keycloak movie-platform-realm.json UUIDs)
        User staff = userRepo.save(User.builder()
                .keycloakId("11111111-1111-4111-8111-111111111111")
                .email("staff@phimbui.vn")
                .firstName("Hải")
                .lastName("Nguyễn Quản Trị")
                .gender("Nam")
                .role(RoleType.STAFF)
                .accountStatus(AccountStatus.ACTIVE)
                .build());

        User customer1 = userRepo.save(User.builder()
                .keycloakId("22222222-2222-4222-8222-222222222222")
                .email("customer@phimbui.vn")
                .firstName("An")
                .lastName("Nguyễn Minh")
                .gender("Nam")
                .role(RoleType.CUSTOMER)
                .accountStatus(AccountStatus.ACTIVE)
                .build());

        User customer2 = userRepo.save(User.builder()
                .keycloakId("33333333-3333-4333-8333-333333333333")
                .email("linh.pham@phimbui.vn")
                .firstName("Linh")
                .lastName("Phạm Khánh")
                .gender("Nữ")
                .role(RoleType.CUSTOMER)
                .accountStatus(AccountStatus.ACTIVE)
                .build());

        User customer3 = userRepo.save(User.builder()
                .keycloakId("44444444-4444-4444-8444-444444444444")
                .email("tuan.le@phimbui.vn")
                .firstName("Tuấn")
                .lastName("Lê Hoàng")
                .gender("Nam")
                .role(RoleType.CUSTOMER)
                .accountStatus(AccountStatus.ACTIVE)
                .build());

        // 2. Seed Taxonomies
        Genre gAction = saveGenre("Hành Động", "hanh-dong", "Phim hành động nghẹt thở, võ thuật đỉnh cao", 1);
        Genre gScifi = saveGenre("Khoa Học Viễn Tưởng", "khoa-hoc-vien-tuong", "Vũ trụ, tương lai và công nghệ đột phá", 2);
        Genre gRomance = saveGenre("Tình Cảm", "tinh-cam", "Những câu chuyện tình yêu sâu lắng, lãng mạn", 3);
        Genre gCostume = saveGenre("Cổ Trang", "co-trang", "Kiếm hiệp, cung đấu và sử thi cổ đại", 4);
        Genre gHorror = saveGenre("Kinh Dị", "kinh-di", "Bí ẩn siêu nhiên, rùng rợn và kịch tính", 5);
        Genre gComedy = saveGenre("Hài Hước", "hai-huoc", "Giải trí nhẹ nhàng, vui tươi đời thường", 6);
        Genre gAnime = saveGenre("Hoạt Hình", "hoat-hinh", "Anime điện ảnh và loạt phim hoạt hình đặc sắc", 7);
        Genre gCrime = saveGenre("Hình Sự", "hinh-su", "Phá án, điều tra và tâm lý tội phạm", 8);
        Genre gDrama = saveGenre("Tâm Lý", "tam-ly", "Chiều sâu nội tâm và câu chuyện nhân sinh", 9);
        Genre gAdventure = saveGenre("Phiêu Lưu", "phieu-luu", "Hành trình khám phá kỳ thú", 10);

        Country cVn = saveCountry("Việt Nam", "viet-nam", 1);
        Country cKr = saveCountry("Hàn Quốc", "han-quoc", 2);
        Country cCn = saveCountry("Trung Quốc", "trung-quoc", 3);
        Country cUs = saveCountry("Âu Mỹ", "au-my", 4);
        Country cJp = saveCountry("Nhật Bản", "nhat-ban", 5);
        Country cTh = saveCountry("Thái Lan", "thai-lan", 6);

        Topic tCinema = saveTopic("Phim Chiếu Rạp", "phim-chieu-rap", "Bom tấn rạp chiếu bản 4K sắc nét", 1);
        Topic tSitcom = saveTopic("Sitcom Đời Thường", "sitcom-doi-thuong", "Cười thả ga cùng những câu chuyện gần gũi", 2);
        Topic tAnime = saveTopic("Anime Tuyển Chọn", "anime-tuyen-chon", "Siêu phẩm hoạt hình Nhật Bản đỉnh cao", 3);
        Topic tWuxia = saveTopic("Cổ Trang Huyền Huyễn", "co-trang-huyen-huyen", "Giang hồ kiếm hiệp & thần thoại kỳ ảo", 4);
        Topic tNoir = saveTopic("Neo-Noir Đêm Khuya", "neo-noir-dem-khuya", "Ánh đèn phố đêm, trinh thám và bí ẩn", 5);
        Topic tSciFiTop = saveTopic("Vũ Trụ & Tương Lai", "vu-tru-tuong-lai", "Du hành liên sao và thế giới Cyberpunk", 6);

        // 3. Seed Cast & Directors
        Person p1 = personRepo.save(Person.builder().fullName("Trần Quang Khải").originalName("Quang Khai Tran")
                .roleType(PersonRoleType.DIRECTOR).nationality("Việt Nam").birthDate(LocalDate.of(1984, 5, 14))
                .portraitUrl("/seed-media/saigon-noir.jpg")
                .biography("Đạo diễn trẻ nổi bật của dòng phim hình sự - neo-noir Việt Nam với phong cách ánh sáng giàu chất thơ.").build());
        Person p2 = personRepo.save(Person.builder().fullName("Lê Hoàng Nam").originalName("Hoang Nam Le")
                .roleType(PersonRoleType.ACTOR).nationality("Việt Nam").birthDate(LocalDate.of(1991, 8, 22))
                .portraitUrl("/seed-media/sitcom-rooftop.jpg")
                .biography("Nam diễn viên thực lực từng giành giải Cánh Diều Vàng với lối diễn nội tâm sắc sảo.").build());
        Person p3 = personRepo.save(Person.builder().fullName("Lâm Vân Hi").originalName("Lin Yunxi")
                .roleType(PersonRoleType.ACTOR).nationality("Trung Quốc").birthDate(LocalDate.of(1993, 11, 3))
                .portraitUrl("/seed-media/sword-epic.jpg")
                .biography("Gương mặt tiêu biểu của dòng phim cổ trang võ hiệp thế hệ mới.").build());
        Person p4 = personRepo.save(Person.builder().fullName("Park Seo-yeon").originalName("박서연")
                .roleType(PersonRoleType.ACTOR).nationality("Hàn Quốc").birthDate(LocalDate.of(1995, 3, 19))
                .portraitUrl("/seed-media/autumn-romance.jpg")
                .biography("Nữ diễn viên truyền hình Hàn Quốc được yêu mến qua loạt phim tình cảm mùa thu.").build());
        Person p5 = personRepo.save(Person.builder().fullName("Marcus Vance").originalName("Marcus Vance")
                .roleType(PersonRoleType.BOTH).nationality("Hoa Kỳ").birthDate(LocalDate.of(1979, 9, 10))
                .portraitUrl("/seed-media/scifi-horizon.jpg")
                .biography("Nhà làm phim khoa học viễn tưởng nổi tiếng với những khung hình IMAX choáng ngợp.").build());
        Person p6 = personRepo.save(Person.builder().fullName("Haruki Sato").originalName("佐藤春樹")
                .roleType(PersonRoleType.DIRECTOR).nationality("Nhật Bản").birthDate(LocalDate.of(1982, 1, 28))
                .portraitUrl("/seed-media/starlight-anime.jpg")
                .biography("Đạo diễn anime bậc thầy về ánh sáng và cảm xúc tuổi trẻ.").build());

        String viSubUrl = publicBaseUrl.replaceAll("/+$", "") + "/subtitles/demo-vi.vtt";
        String enSubUrl = publicBaseUrl.replaceAll("/+$", "") + "/subtitles/demo-en.vtt";

        // 4. Seed 12 Films (Movies, Series, Upcoming, Draft)
        Film f1 = filmRepo.save(Film.builder()
                .viTitle("Đêm Sài Gòn Không Ngủ")
                .originalTitle("Sleepless Saigon")
                .slug("dem-sai-gon-khong-ngu")
                .format(FilmFormat.MOVIE)
                .synopsis("Giữa cơn mưa đêm Sài Gòn dưới ánh đèn đường vàng rực, một thám tử từng bị đình chỉ buộc phải lần theo chuỗi manh mối bí ẩn kéo dài suốt 15 năm để giải cứu nhân chứng cuối cùng trước bình minh.")
                .releaseYear(2026).durationMinutes(128).ageRating("16+").qualityBadge("4K")
                .releaseStatus(ReleaseStatus.COMPLETED).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/saigon-noir.jpg").backdropUrl("/seed-media/saigon-noir.jpg")
                .trailerUrl(MP4_TEARS).averageRating(new BigDecimal("9.2")).viewCount(184520L)
                .genres(Set.of(gCrime, gAction, gDrama)).countries(Set.of(cVn)).topics(Set.of(tCinema, tNoir))
                .build());
        addMovieSources(f1, true, true, false, viSubUrl, enSubUrl);

        Film f2 = filmRepo.save(Film.builder()
                .viTitle("Kiếm Ảnh Trường An")
                .originalTitle("Shadow of Chang'an")
                .slug("kiem-anh-truong-an")
                .format(FilmFormat.SERIES)
                .synopsis("Trên đỉnh Trường An phủ sương mờ và ánh đèn lồng đỏ, đệ tử cuối cùng của phái Kiếm Ảnh phải đối đầu âm mưu triều chính nhằm bảo vệ bí tịch cổ truyền và gìn giữ thái bình cho giang hồ.")
                .releaseYear(2026).durationMinutes(48).ageRating("13+").qualityBadge("4K")
                .releaseStatus(ReleaseStatus.ONGOING).totalPlannedEpisodes(24).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/sword-epic.jpg").backdropUrl("/seed-media/sword-epic.jpg")
                .trailerUrl(MP4_SINTEL).averageRating(new BigDecimal("8.9")).viewCount(246800L)
                .genres(Set.of(gCostume, gAction, gAdventure)).countries(Set.of(cCn)).topics(Set.of(tWuxia))
                .build());
        Episode f2Ep1 = addSeriesEpisodes(f2, 1, "Phần 1: Khởi Nguyên Kiếm Ảnh", 2026, 6, true, false, true, viSubUrl, enSubUrl);
        addSeriesEpisodes(f2, 2, "Phần 2: Huyết Chiến Trường An", 2026, 2, true, false, true, viSubUrl, enSubUrl);

        Film f3 = filmRepo.save(Film.builder()
                .viTitle("Chân Trời Vô Cực")
                .originalTitle("Beyond the Horizon")
                .slug("chan-troi-vo-cuc")
                .format(FilmFormat.MOVIE)
                .synopsis("Năm 2089, phi hành đoàn tàu Helios-9 vượt qua lỗ sâu ngoài quỹ đạo Sao Thổ và phát hiện một hành tinh mang tín hiệu trí tuệ cổ xưa có thể định đoạt tương lai nhân loại.")
                .releaseYear(2025).durationMinutes(146).ageRating("13+").qualityBadge("4K")
                .releaseStatus(ReleaseStatus.COMPLETED).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/scifi-horizon.jpg").backdropUrl("/seed-media/scifi-horizon.jpg")
                .trailerUrl(MP4_TEARS).averageRating(new BigDecimal("9.4")).viewCount(312400L)
                .genres(Set.of(gScifi, gAdventure, gDrama)).countries(Set.of(cUs)).topics(Set.of(tCinema, tSciFiTop))
                .build());
        addMovieSources(f3, true, true, true, viSubUrl, enSubUrl);

        Film f4 = filmRepo.save(Film.builder()
                .viTitle("Mùa Thu Ở Seoul")
                .originalTitle("Autumn in Seoul")
                .slug("mua-thu-o-seoul")
                .format(FilmFormat.SERIES)
                .synopsis("Hai kiến trúc sư mang những vết thương quá khứ tình cờ gặp lại nhau dưới hàng cây ngân hạnh vàng rực bên ánh đèn đường Seoul, viết tiếp bản tình ca dang dở từ bảy năm trước.")
                .releaseYear(2026).durationMinutes(62).ageRating("Mọi độ tuổi").qualityBadge("Full HD")
                .releaseStatus(ReleaseStatus.ONGOING).totalPlannedEpisodes(16).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/autumn-romance.jpg").backdropUrl("/seed-media/autumn-romance.jpg")
                .trailerUrl(MP4_BIG_BUCK).averageRating(new BigDecimal("9.0")).viewCount(219300L)
                .genres(Set.of(gRomance, gDrama)).countries(Set.of(cKr)).topics(Set.of(tNoir))
                .build());
        Episode f4Ep1 = addSeriesEpisodes(f4, 1, "Mùa 1", 2026, 6, true, true, false, viSubUrl, enSubUrl);

        Film f5 = filmRepo.save(Film.builder()
                .viTitle("Chuyến Tàu Ánh Sao")
                .originalTitle("Starlight Express")
                .slug("chuyen-tau-anh-sao")
                .format(FilmFormat.MOVIE)
                .synopsis("Vào đêm sao băng ngàn năm có một, cô nữ sinh Aoi bước lên đoàn tàu hơi nước lướt trên mặt biển phản chiếu dải ngân hà, khởi đầu hành trình chữa lành ký ức cùng người bạn thời thơ ấu.")
                .releaseYear(2025).durationMinutes(112).ageRating("Mọi độ tuổi").qualityBadge("4K")
                .releaseStatus(ReleaseStatus.COMPLETED).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/starlight-anime.jpg").backdropUrl("/seed-media/starlight-anime.jpg")
                .trailerUrl(MP4_SINTEL).averageRating(new BigDecimal("9.5")).viewCount(289100L)
                .genres(Set.of(gAnime, gRomance, gAdventure)).countries(Set.of(cJp)).topics(Set.of(tAnime, tCinema))
                .build());
        addMovieSources(f5, true, false, true, viSubUrl, enSubUrl);

        Film f6 = filmRepo.save(Film.builder()
                .viTitle("Điệp Vụ Hắc Ám")
                .originalTitle("Blackout Protocol")
                .slug("diep-vu-hac-am")
                .format(FilmFormat.MOVIE)
                .synopsis("Một cựu đặc vụ tinh nhuệ chỉ còn 6 giờ đồng hồ giữa thành phố bị cắt điện hoàn toàn để ngăn chặn vụ đánh cắp hệ thống vệ tinh quốc tế trên cây cầu treo rực lửa.")
                .releaseYear(2025).durationMinutes(119).ageRating("16+").qualityBadge("4K")
                .releaseStatus(ReleaseStatus.COMPLETED).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/heist-action.jpg").backdropUrl("/seed-media/heist-action.jpg")
                .trailerUrl(MP4_TEARS).averageRating(new BigDecimal("8.5")).viewCount(163200L)
                .genres(Set.of(gAction, gCrime)).countries(Set.of(cUs)).topics(Set.of(tCinema, tNoir))
                .build());
        addMovieSources(f6, true, true, false, viSubUrl, enSubUrl);

        Film f7 = filmRepo.save(Film.builder()
                .viTitle("Ngôi Nhà Cuối Hẻm")
                .originalTitle("The Villa at Alley's End")
                .slug("ngoi-nha-cuoi-hem")
                .format(FilmFormat.MOVIE)
                .synopsis("Chuyển về căn biệt thự cổ ẩn sâu trong rừng thông Đà Lạt để phục chế tranh cũ, họa sĩ trẻ Minh Nhật dần phát hiện ánh đèn vàng tầng áp mái luôn tự bật sáng vào đúng 3 giờ sáng.")
                .releaseYear(2025).durationMinutes(104).ageRating("18+").qualityBadge("Full HD")
                .releaseStatus(ReleaseStatus.COMPLETED).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/horror-villa.jpg").backdropUrl("/seed-media/horror-villa.jpg")
                .trailerUrl(MP4_ELEPHANT).averageRating(new BigDecimal("8.3")).viewCount(142900L)
                .genres(Set.of(gHorror, gDrama)).countries(Set.of(cVn)).topics(Set.of(tCinema))
                .build());
        addMovieSources(f7, false, true, false, viSubUrl, enSubUrl);

        Film f8 = filmRepo.save(Film.builder()
                .viTitle("Xóm Trọ Đèn Vàng")
                .originalTitle("Golden Lamp Boarding House")
                .slug("xom-tro-den-vang")
                .format(FilmFormat.SERIES)
                .synopsis("Năm bạn trẻ với năm tính cách trái ngược cùng sống chung dưới mái sân thượng đèn vàng giữa lòng Hà Nội, tạo nên vô vàn tình huống dở khóc dở cười ấm áp tình bạn.")
                .releaseYear(2026).durationMinutes(32).ageRating("Mọi độ tuổi").qualityBadge("Full HD")
                .releaseStatus(ReleaseStatus.COMPLETED).totalPlannedEpisodes(6).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/sitcom-rooftop.jpg").backdropUrl("/seed-media/sitcom-rooftop.jpg")
                .trailerUrl(MP4_BIG_BUCK).averageRating(new BigDecimal("8.8")).viewCount(158700L)
                .genres(Set.of(gComedy, gDrama)).countries(Set.of(cVn)).topics(Set.of(tSitcom))
                .build());
        addSeriesEpisodes(f8, 1, "Mùa 1", 2026, 6, false, true, false, viSubUrl, enSubUrl);

        Film f9 = filmRepo.save(Film.builder()
                .viTitle("Thành Phố Ánh Đèn")
                .originalTitle("Neon Dusk 2099")
                .slug("thanh-pho-anh-den")
                .format(FilmFormat.SERIES)
                .synopsis("Trong đại đô thị Neo-Tokyo ngập mưa năm 2099, thám tử mạng Kaito truy tìm bóng ma kỹ thuật số đang đánh cắp ký ức của cư dân qua mạng lưới thực tế ảo.")
                .releaseYear(2026).durationMinutes(26).ageRating("16+").qualityBadge("4K")
                .releaseStatus(ReleaseStatus.ONGOING).totalPlannedEpisodes(12).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/cyberpunk-neon.jpg").backdropUrl("/seed-media/cyberpunk-neon.jpg")
                .trailerUrl(MP4_TEARS).averageRating(new BigDecimal("9.1")).viewCount(198400L)
                .genres(Set.of(gAnime, gScifi, gCrime)).countries(Set.of(cJp)).topics(Set.of(tAnime, tSciFiTop))
                .build());
        addSeriesEpisodes(f9, 1, "Mùa 1: Mạng Lưới Ảo", 2026, 5, true, false, true, viSubUrl, enSubUrl);

        Film f10 = filmRepo.save(Film.builder()
                .viTitle("Bản Giao Hưởng Đêm Đông")
                .originalTitle("Winter Nocturne")
                .slug("ban-giao-huong-dem-dong")
                .format(FilmFormat.SERIES)
                .synopsis("Một nghệ sĩ dương cầm tài năng mất thính lực sau biến cố gặp gỡ nhà sản xuất âm nhạc trẻ tuổi tại Seoul, cùng nhau đánh thức thanh âm kỳ diệu giữa mùa đông tuyết trắng.")
                .releaseYear(2024).durationMinutes(58).ageRating("13+").qualityBadge("Full HD")
                .releaseStatus(ReleaseStatus.COMPLETED).totalPlannedEpisodes(4).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/autumn-romance.jpg").backdropUrl("/seed-media/autumn-romance.jpg")
                .trailerUrl(MP4_SINTEL).averageRating(new BigDecimal("8.6")).viewCount(117600L)
                .genres(Set.of(gRomance, gDrama)).countries(Set.of(cKr)).topics(Set.of(tNoir))
                .build());
        addSeriesEpisodes(f10, 1, "Mùa 1", 2024, 4, true, true, false, viSubUrl, enSubUrl);

        // Upcoming / Trailer-Only Film (tests BR-CM-03: zero active streams)
        Film f11 = filmRepo.save(Film.builder()
                .viTitle("Huyền Thoại Đại Dương Sâu")
                .originalTitle("Abyssal Legends")
                .slug("huyen-thoai-dai-duong-sau")
                .format(FilmFormat.MOVIE)
                .synopsis("Siêu phẩm phiêu lưu thám hiểm rãnh Mariana dự kiến khởi chiếu cuối năm — hiện đã có bản Trailer chính thức 4K.")
                .releaseYear(2027).durationMinutes(135).ageRating("13+").qualityBadge("4K")
                .releaseStatus(ReleaseStatus.UPCOMING).visibility(Visibility.PUBLISHED)
                .posterUrl("/seed-media/scifi-horizon.jpg").backdropUrl("/seed-media/scifi-horizon.jpg")
                .trailerUrl(MP4_SINTEL).averageRating(new BigDecimal("0.0")).viewCount(41200L)
                .genres(Set.of(gAdventure, gScifi)).countries(Set.of(cUs)).topics(Set.of(tCinema, tSciFiTop))
                .build());

        // Draft Film (tests BR-CM-01: hidden from public, visible in Staff Portal)
        filmRepo.save(Film.builder()
                .viTitle("Dự Án Mật 404 (Bản Nháp)")
                .originalTitle("Classified Project 404")
                .slug("du-an-mat-404")
                .format(FilmFormat.MOVIE)
                .synopsis("Tác phẩm đang chờ hoàn thiện nguồn phát và phụ đề trước khi xuất bản ra danh mục công khai.")
                .releaseYear(2026).durationMinutes(110).ageRating("16+").qualityBadge("Full HD")
                .releaseStatus(ReleaseStatus.UPCOMING).visibility(Visibility.DRAFT)
                .posterUrl("/seed-media/heist-action.jpg").backdropUrl("/seed-media/heist-action.jpg")
                .genres(Set.of(gAction)).countries(Set.of(cVn))
                .build());

        // 5. Credits
        linkCredit(f1, p1, CreditRole.DIRECTOR, null, 1);
        linkCredit(f1, p2, CreditRole.ACTOR, "Thám tử Minh Khang", 2);
        linkCredit(f2, p3, CreditRole.ACTOR, "Kiếm khách Lăng Tiêu", 1);
        linkCredit(f3, p5, CreditRole.DIRECTOR, null, 1);
        linkCredit(f4, p4, CreditRole.ACTOR, "Kiến trúc sư Ji-won", 1);
        linkCredit(f5, p6, CreditRole.DIRECTOR, null, 1);
        linkCredit(f7, p1, CreditRole.DIRECTOR, null, 1);
        linkCredit(f8, p2, CreditRole.ACTOR, "Anh chủ trọ Tuấn", 1);
        linkCredit(f9, p6, CreditRole.DIRECTOR, null, 1);
        linkCredit(f10, p4, CreditRole.ACTOR, "Nghệ sĩ Seo-hyun", 1);

        // 6. Homepage Hero Banners
        bannerRepo.save(HomepageBanner.builder().film(f1)
                .tagline("Độc quyền 4K không quảng cáo — Neo-Noir Việt Nam xuất sắc nhất năm")
                .bannerImageUrl("/seed-media/saigon-noir.jpg").displayOrder(1).isActive(true).build());
        bannerRepo.save(HomepageBanner.builder().film(f2)
                .tagline("Cổ trang kiếm hiệp đỉnh cao — Cập nhật tập mới song song mỗi tối")
                .bannerImageUrl("/seed-media/sword-epic.jpg").displayOrder(2).isActive(true).build());
        bannerRepo.save(HomepageBanner.builder().film(f3)
                .tagline("Hành trình vượt biên giới vũ trụ chuẩn âm thanh vòm 4K HDR")
                .bannerImageUrl("/seed-media/scifi-horizon.jpg").displayOrder(3).isActive(true).build());
        bannerRepo.save(HomepageBanner.builder().film(f4)
                .tagline("Bản tình ca lãng mạn sưởi ấm những đêm thu Seoul")
                .bannerImageUrl("/seed-media/autumn-romance.jpg").displayOrder(4).isActive(true).build());
        bannerRepo.save(HomepageBanner.builder().film(f5)
                .tagline("Siêu phẩm Anime điện ảnh làm rung động hàng triệu trái tim")
                .bannerImageUrl("/seed-media/starlight-anime.jpg").displayOrder(5).isActive(true).build());

        // 7. Customer Engagement (Favorites, Watchlists, Watch History, Comments, Ratings)
        favoriteRepo.save(Favorite.builder().id(new FavoriteId(customer1.getId(), f1.getId())).user(customer1).film(f1).build());
        favoriteRepo.save(Favorite.builder().id(new FavoriteId(customer1.getId(), f3.getId())).user(customer1).film(f3).build());
        favoriteRepo.save(Favorite.builder().id(new FavoriteId(customer1.getId(), f5.getId())).user(customer1).film(f5).build());
        favoriteRepo.save(Favorite.builder().id(new FavoriteId(customer2.getId(), f2.getId())).user(customer2).film(f2).build());
        favoriteRepo.save(Favorite.builder().id(new FavoriteId(customer2.getId(), f4.getId())).user(customer2).film(f4).build());

        Watchlist wl1 = watchlistRepo.save(Watchlist.builder().user(customer1).name("Cày Cuối Tuần 4K").build());
        watchlistItemRepo.save(WatchlistItem.builder().id(new WatchlistItemId(wl1.getId(), f1.getId())).watchlist(wl1).film(f1).build());
        watchlistItemRepo.save(WatchlistItem.builder().id(new WatchlistItemId(wl1.getId(), f3.getId())).watchlist(wl1).film(f3).build());
        watchlistItemRepo.save(WatchlistItem.builder().id(new WatchlistItemId(wl1.getId(), f6.getId())).watchlist(wl1).film(f6).build());

        Watchlist wl2 = watchlistRepo.save(Watchlist.builder().user(customer1).name("Anime & Phim Bộ Hay").build());
        watchlistItemRepo.save(WatchlistItem.builder().id(new WatchlistItemId(wl2.getId(), f5.getId())).watchlist(wl2).film(f5).build());
        watchlistItemRepo.save(WatchlistItem.builder().id(new WatchlistItemId(wl2.getId(), f9.getId())).watchlist(wl2).film(f9).build());

        watchHistoryRepo.save(WatchHistory.builder().user(customer1).film(f1).lastTimestampSeconds(2140)
                .progressPercent(new BigDecimal("35.50")).lastWatchedAt(LocalDateTime.now().minusHours(2)).build());
        watchHistoryRepo.save(WatchHistory.builder().user(customer1).film(f2).episode(f2Ep1).lastTimestampSeconds(1620)
                .progressPercent(new BigDecimal("56.25")).lastWatchedAt(LocalDateTime.now().minusHours(5)).build());
        watchHistoryRepo.save(WatchHistory.builder().user(customer1).film(f4).episode(f4Ep1).lastTimestampSeconds(910)
                .progressPercent(new BigDecimal("24.40")).lastWatchedAt(LocalDateTime.now().minusDays(1)).build());

        Comment c1 = commentRepo.save(Comment.builder().user(customer1).film(f1)
                .content("Màu phim đêm Sài Gòn đỉnh thực sự! Ánh đèn vàng và nhạc nền cuốn hút từ phút đầu tiên.")
                .hasSpoiler(false).status(CommentStatus.PUBLISHED).build());
        commentRepo.save(Comment.builder().user(customer2).film(f1).parentComment(c1)
                .content("Đồng ý luôn, xem bản 4K trên Phim Bụi mượt không bị giật chút nào.")
                .hasSpoiler(false).status(CommentStatus.PUBLISHED).build());
        commentRepo.save(Comment.builder().user(customer2).film(f1)
                .content("Cảnh cuối khi nhân chứng thực sự lộ diện chính là người đồng đội năm xưa khiến mình nổi da gà!")
                .hasSpoiler(true).status(CommentStatus.PUBLISHED).build());
        commentRepo.save(Comment.builder().user(customer3).film(f2)
                .content("Link web quảng cáo rác spam tại đây... [Bình luận bị người dùng báo cáo để Staff kiểm duyệt]")
                .hasSpoiler(false).status(CommentStatus.FLAGGED).build());
        commentRepo.save(Comment.builder().user(customer1).film(f3)
                .content("Cảnh phi hành gia đứng trước hành tinh có vành đai vàng đẹp không khác gì xem ngoài rạp IMAX.")
                .hasSpoiler(false).status(CommentStatus.PUBLISHED).build());

        ratingRepo.save(Rating.builder().user(customer1).film(f1).score(9).reviewText("Kịch bản chặt chẽ, quay phim xuất sắc.").build());
        ratingRepo.save(Rating.builder().user(customer2).film(f1).score(10).reviewText("Tuyệt phẩm hình sự Việt Nam!").build());
        ratingRepo.save(Rating.builder().user(customer1).film(f3).score(10).reviewText("Hiệu ứng âm thanh và hình ảnh 4K quá mãn nhãn.").build());
        ratingRepo.save(Rating.builder().user(customer2).film(f2).score(9).reviewText("Đánh kiếm đẹp mắt, cốt truyện cuốn.").build());

        // 8. Sample Playback Issue Reports & Audit Logs
        List<StreamingSource> f1Sources = sourceRepo.findByFilmIdOrderByPriorityOrderAsc(f1.getId());
        StreamingSource sampleSrc = f1Sources.isEmpty() ? null : f1Sources.get(0);
        issueRepo.save(IssueReport.builder()
                .reporter(customer1).film(f1).streamingSource(sampleSrc)
                .issueCategory(IssueCategory.SUBTITLE_ISSUE)
                .note("Phụ đề tiếng Việt ở phút 42:10 hơi nhanh khoảng 1 giây so với thoại.")
                .status(IssueStatus.OPEN).build());
        issueRepo.save(IssueReport.builder()
                .reporter(null).film(f2).episode(f2Ep1)
                .issueCategory(IssueCategory.VIDEO_NOT_LOADING)
                .note("Server #2 thỉnh thoảng bị dừng tải khi chuyển sang chất lượng 4K.")
                .status(IssueStatus.OPEN).build());

        auditRepo.save(AuditLog.builder()
                .staffUser(staff).actionType("PUBLISH_FILM").targetEntity("FILM").targetEntityId(f1.getId())
                .reason("Xuất bản phim Đêm Sài Gòn Không Ngủ lên trang chủ /phimhay").build());
        auditRepo.save(AuditLog.builder()
                .staffUser(staff).actionType("CREATE_BANNER").targetEntity("HOMEPAGE_BANNER").targetEntityId(f1.getId())
                .reason("Gắn banner vị trí #1 cho chiến dịch phim cuối tuần").build());

        seedExtendedCatalogFilms();
        log.info("Phim Bụi seed dataset initialized successfully (26+ films, 24 tables ready).");
    }

    private void migrateExistingAgeRatingsAndTopUpCatalog() {
        List<Film> all = filmRepo.findAll();
        boolean changed = false;
        for (Film f : all) {
            String normalized = FilmQueryServiceImpl.normalizeAgeRatingDisplay(f.getAgeRating());
            if (normalized != null && !normalized.equals(f.getAgeRating())) {
                f.setAgeRating(normalized);
                changed = true;
            }
        }
        if (changed) {
            filmRepo.saveAll(all);
            log.info("Normalized legacy age ratings (P/T13/T16/T18 -> Mọi độ tuổi/13+/16+/18+).");
        }
        if (filmRepo.countByVisibilityAndIsDeletedFalse(Visibility.PUBLISHED) < 24) {
            seedExtendedCatalogFilms();
        }
    }

    private void seedExtendedCatalogFilms() {
        Map<String, Genre> genres = new HashMap<>();
        genreRepo.findAll().forEach(g -> genres.put(g.getSlug(), g));
        Map<String, Country> countries = new HashMap<>();
        countryRepo.findAll().forEach(c -> countries.put(c.getSlug(), c));
        Map<String, Topic> topics = new HashMap<>();
        topicRepo.findAll().forEach(t -> topics.put(t.getSlug(), t));

        String viSubUrl = publicBaseUrl.replaceAll("/+$", "") + "/subtitles/demo-vi.vtt";
        String enSubUrl = publicBaseUrl.replaceAll("/+$", "") + "/subtitles/demo-en.vtt";

        record ExtraFilmSpec(
                String viTitle, String origTitle, String slug, FilmFormat format,
                String synopsis, int year, int duration, String ageRating, String quality,
                ReleaseStatus status, Integer plannedEps, String artwork,
                String rating, long views, String[] gSlugs, String[] cSlugs, String[] tSlugs,
                boolean vietsub, boolean tm, boolean lt
        ) {}

        List<ExtraFilmSpec> specs = List.of(
                new ExtraFilmSpec("Ánh Đèn Bến Cảng", "Harbor Lights", "anh-den-ben-cang", FilmFormat.MOVIE,
                        "Giữa bến cảng Hải Phòng đêm sương mù, một kỹ sư hàng hải vô tình phát hiện đường dây buôn lậu cổ vật xuyên quốc gia.",
                        2025, 118, "16+", "4K", ReleaseStatus.COMPLETED, null, "/seed-media/saigon-noir.jpg",
                        "8.7", 131400L, new String[]{"hinh-su", "hanh-dong"}, new String[]{"viet-nam"}, new String[]{"phim-chieu-rap", "neo-noir-dem-khuya"},
                        true, true, false),
                new ExtraFilmSpec("Tuyết Rơi Trên Đỉnh Côn Lôn", "Snow Over Kunlun", "tuyet-roi-tren-dinh-con-lon", FilmFormat.SERIES,
                        "Hành trình truy tìm thanh bảo kiếm thất lạc giữa băng tuyết Côn Lôn của hai vị thiếu hiệp đối đầu từ hai môn phái thù địch.",
                        2026, 46, "13+", "4K", ReleaseStatus.ONGOING, 32, "/seed-media/sword-epic.jpg",
                        "9.1", 204500L, new String[]{"co-trang", "hanh-dong", "phieu-luu"}, new String[]{"trung-quoc"}, new String[]{"co-trang-huyen-huyen"},
                        true, false, true),
                new ExtraFilmSpec("Quỹ Đạo Sao Hỏa", "Martian Orbit", "quy-dao-sao-hoa", FilmFormat.MOVIE,
                        "Trạm nghiên cứu đầu tiên trên Sao Hỏa mất liên lạc với Trái Đất khi một cơn bão từ khổng lồ hé lộ công trình ngầm hàng triệu năm tuổi.",
                        2026, 138, "13+", "4K", ReleaseStatus.COMPLETED, null, "/seed-media/scifi-horizon.jpg",
                        "8.9", 176200L, new String[]{"khoa-hoc-vien-tuong", "phieu-luu"}, new String[]{"au-my"}, new String[]{"phim-chieu-rap", "vu-tru-tuong-lai"},
                        true, true, true),
                new ExtraFilmSpec("Quán Cà Phê Phố Cổ", "Old Quarter Espresso", "quan-ca-phe-pho-co", FilmFormat.SERIES,
                        "Những cuộc gặp gỡ ấm áp tại quán cà phê nhỏ cuối phố cổ Hà Nội, nơi mỗi tách cà phê trứng mở ra một câu chuyện chữa lành.",
                        2025, 38, "Mọi độ tuổi", "Full HD", ReleaseStatus.COMPLETED, 8, "/seed-media/sitcom-rooftop.jpg",
                        "8.8", 124900L, new String[]{"hai-huoc", "tinh-cam", "tam-ly"}, new String[]{"viet-nam"}, new String[]{"sitcom-doi-thuong"},
                        false, true, false),
                new ExtraFilmSpec("Bản Đồ Ký Ức", "Atlas of Memories", "ban-do-ky-uc", FilmFormat.SERIES,
                        "Một nữ nhà báo Hàn Quốc và bác sĩ thần kinh hợp tác giải mã chuỗi nhật ký viết từ năm 1998 mang theo manh mối về vụ mất tích bí ẩn.",
                        2025, 60, "13+", "Full HD", ReleaseStatus.COMPLETED, 12, "/seed-media/autumn-romance.jpg",
                        "9.0", 189300L, new String[]{"tinh-cam", "tam-ly", "hinh-su"}, new String[]{"han-quoc"}, new String[]{"neo-noir-dem-khuya"},
                        true, true, false),
                new ExtraFilmSpec("Bầu Trời Kyoto Mùa Hạ", "Kyoto Summer Sky", "bau-troi-kyoto-mua-ha", FilmFormat.MOVIE,
                        "Hai người bạn trung học cùng nhau chế tạo chiếc máy chiếu phim cũ để chiếu lại bộ phim bị thất lạc của ông nội trong đêm lễ hội pháo hoa.",
                        2024, 108, "Mọi độ tuổi", "4K", ReleaseStatus.COMPLETED, null, "/seed-media/starlight-anime.jpg",
                        "9.3", 231700L, new String[]{"hoat-hinh", "tinh-cam", "tam-ly"}, new String[]{"nhat-ban"}, new String[]{"anime-tuyen-chon", "phim-chieu-rap"},
                        true, false, true),
                new ExtraFilmSpec("Vụ Cướp Thế Kỷ Ở Bangkok", "Bangkok Midnight Heist", "vu-cuop-the-ky-o-bangkok", FilmFormat.MOVIE,
                        "Băng nhóm kỹ sư công nghệ cao lên kế hoạch đột nhập kho dữ liệu ngân hàng ngầm giữa đêm lễ hội Songkran sôi động.",
                        2025, 122, "16+", "4K", ReleaseStatus.COMPLETED, null, "/seed-media/heist-action.jpg",
                        "8.4", 149800L, new String[]{"hanh-dong", "hinh-su"}, new String[]{"thai-lan"}, new String[]{"phim-chieu-rap"},
                        true, true, false),
                new ExtraFilmSpec("Hành Lang Tầng 13", "Corridor Thirteen", "hanh-lang-tang-13", FilmFormat.MOVIE,
                        "Một bác sĩ trực đêm tại bệnh viện cổ ngoại ô bắt đầu nghe thấy tiếng bước chân và hồi chuông gọi từ căn phòng bệnh đã đóng cửa suốt 20 năm.",
                        2024, 99, "18+", "Full HD", ReleaseStatus.COMPLETED, null, "/seed-media/horror-villa.jpg",
                        "8.1", 136500L, new String[]{"kinh-di", "tam-ly"}, new String[]{"thai-lan"}, new String[]{"phim-chieu-rap"},
                        true, true, false),
                new ExtraFilmSpec("Giao Thức Bóng Ma", "Ghost Protocol Zero", "giao-thuc-bong-ma", FilmFormat.SERIES,
                        "Đội điều tra an ninh mạng đối đầu trí tuệ nhân tạo tự nhận thức ẩn mình trong hạ tầng tàu điện ngầm Tokyo năm 2088.",
                        2026, 28, "16+", "4K", ReleaseStatus.ONGOING, 12, "/seed-media/cyberpunk-neon.jpg",
                        "9.0", 172100L, new String[]{"hoat-hinh", "khoa-hoc-vien-tuong", "hanh-dong"}, new String[]{"nhat-ban"}, new String[]{"anime-tuyen-chon", "vu-tru-tuong-lai"},
                        true, false, true),
                new ExtraFilmSpec("Thư Gửi Từ Busan", "Letters from Busan", "thu-gui-tu-busan", FilmFormat.MOVIE,
                        "Mỗi mùa thu, những lá thư viết tay không địa chỉ người gửi lại xuất hiện tại hiệu sách ven biển Busan, kết nối hai tâm hồn cách biệt thời gian.",
                        2024, 115, "Mọi độ tuổi", "Full HD", ReleaseStatus.COMPLETED, null, "/seed-media/autumn-romance.jpg",
                        "8.8", 141200L, new String[]{"tinh-cam", "tam-ly"}, new String[]{"han-quoc"}, new String[]{"phim-chieu-rap"},
                        true, true, false),
                new ExtraFilmSpec("Huyết Chiến Thành Cổ", "Siege of the Citadel", "huyet-chien-thanh-co", FilmFormat.MOVIE,
                        "Ba trăm binh sĩ trấn giữ tòa thành biên ải suốt bảy đêm tuyết rơi để bảo vệ tuyến đường tiếp tế sống còn của vương triều.",
                        2025, 134, "16+", "4K", ReleaseStatus.COMPLETED, null, "/seed-media/sword-epic.jpg",
                        "8.7", 191600L, new String[]{"co-trang", "hanh-dong"}, new String[]{"trung-quoc"}, new String[]{"co-trang-huyen-huyen", "phim-chieu-rap"},
                        true, true, true),
                new ExtraFilmSpec("Những Kẻ Gác Đêm", "Nightwatchmen", "nhung-ke-gac-dem", FilmFormat.SERIES,
                        "Loạt phim hình sự tâm lý gay cấn theo chân tổ trọng án đêm khuya điều tra những vụ án bị bỏ ngỏ hàng thập kỷ tại Chicago.",
                        2025, 52, "18+", "4K", ReleaseStatus.COMPLETED, 8, "/seed-media/heist-action.jpg",
                        "8.9", 164800L, new String[]{"hinh-su", "tam-ly", "hanh-dong"}, new String[]{"au-my"}, new String[]{"neo-noir-dem-khuya"},
                        true, true, false),
                new ExtraFilmSpec("Căn Hộ Trên Mây", "Cloudline Apartment", "can-ho-tren-may", FilmFormat.SERIES,
                        "Bốn người bạn cùng thuê căn hộ tầng áp mái giữa Sài Gòn rộn ràng, cùng nhau theo đuổi ước mơ âm nhạc, ẩm thực và khởi nghiệp.",
                        2026, 35, "Mọi độ tuổi", "Full HD", ReleaseStatus.ONGOING, 16, "/seed-media/sitcom-rooftop.jpg",
                        "8.6", 118400L, new String[]{"hai-huoc", "tinh-cam"}, new String[]{"viet-nam"}, new String[]{"sitcom-doi-thuong"},
                        false, true, false),
                new ExtraFilmSpec("Điệu Nhảy Dưới Cơn Mưa Neon", "Neon Rain Waltz", "dieu-nhay-duoi-con-mua-neon", FilmFormat.MOVIE,
                        "Một nữ nhạc công jazz và tay đua đường phố gặp nhau trong đêm mưa tầm tã ở Neo-Saigon 2077, cùng chạy trốn khỏi tập đoàn giám sát ký ức.",
                        2026, 124, "16+", "4K", ReleaseStatus.COMPLETED, null, "/seed-media/cyberpunk-neon.jpg",
                        "9.2", 209400L, new String[]{"khoa-hoc-vien-tuong", "hanh-dong", "tinh-cam"}, new String[]{"au-my", "viet-nam"}, new String[]{"vu-tru-tuong-lai", "neo-noir-dem-khuya"},
                        true, true, false),
                new ExtraFilmSpec("Khúc Hát Rừng Thông", "Whispering Pines", "khuc-hat-rung-thong", FilmFormat.SERIES,
                        "Một gia đình trẻ chuyển lên cao nguyên nghỉ dưỡng phát hiện những bản thu âm kỳ lạ giấu dưới tầng hầm căn nhà gỗ giữa rừng thông.",
                        2025, 48, "18+", "Full HD", ReleaseStatus.COMPLETED, 6, "/seed-media/horror-villa.jpg",
                        "8.4", 129700L, new String[]{"kinh-di", "hinh-su", "tam-ly"}, new String[]{"viet-nam"}, new String[]{"neo-noir-dem-khuya"},
                        false, true, false)
        );

        int added = 0;
        for (ExtraFilmSpec spec : specs) {
            if (filmRepo.existsBySlug(spec.slug())) {
                continue;
            }
            Set<Genre> gSet = new HashSet<>();
            for (String s : spec.gSlugs()) if (genres.containsKey(s)) gSet.add(genres.get(s));
            Set<Country> cSet = new HashSet<>();
            for (String s : spec.cSlugs()) if (countries.containsKey(s)) cSet.add(countries.get(s));
            Set<Topic> tSet = new HashSet<>();
            for (String s : spec.tSlugs()) if (topics.containsKey(s)) tSet.add(topics.get(s));

            Film film = filmRepo.save(Film.builder()
                    .viTitle(spec.viTitle())
                    .originalTitle(spec.origTitle())
                    .slug(spec.slug())
                    .format(spec.format())
                    .synopsis(spec.synopsis())
                    .releaseYear(spec.year())
                    .durationMinutes(spec.duration())
                    .ageRating(spec.ageRating())
                    .qualityBadge(spec.quality())
                    .releaseStatus(spec.status())
                    .totalPlannedEpisodes(spec.plannedEps())
                    .visibility(Visibility.PUBLISHED)
                    .posterUrl(spec.artwork())
                    .backdropUrl(spec.artwork())
                    .trailerUrl(MP4_SINTEL)
                    .averageRating(new BigDecimal(spec.rating()))
                    .viewCount(spec.views())
                    .genres(gSet)
                    .countries(cSet)
                    .topics(tSet)
                    .build());

            if (spec.format() == FilmFormat.MOVIE) {
                addMovieSources(film, spec.vietsub(), spec.tm(), spec.lt(), viSubUrl, enSubUrl);
            } else {
                addSeriesEpisodes(film, 1, "Mùa 1", spec.year(), 4, spec.vietsub(), spec.tm(), spec.lt(), viSubUrl, enSubUrl);
            }
            added++;
        }
        if (added > 0) {
            log.info("Topped up catalog with {} additional published films for multi-page cursor pagination.", added);
        }
    }

    private void seedLocalAuthCredentials() {
        identityService.seedLocalCredential("staff@phimbui.vn", "Staff@123");
        identityService.seedLocalCredential("customer@phimbui.vn", "Customer@123");
        identityService.seedLocalCredential("linh.pham@phimbui.vn", "Customer@123");
        identityService.seedLocalCredential("tuan.le@phimbui.vn", "Customer@123");
    }

    private void seedLocalDemoSubtitles() {
        try {
            Path subDir = Paths.get(localDir, "subtitles").toAbsolutePath().normalize();
            Files.createDirectories(subDir);
            String viVtt = """
                    WEBVTT

                    00:00:01.000 --> 00:00:06.000
                    Chào mừng bạn đến với Phim Bụi — Phim nét không bụi.

                    00:00:06.500 --> 00:00:13.000
                    Trải nghiệm xem phim 4K mượt mà, không quảng cáo, hỗ trợ Vietsub, Thuyết minh & Lồng tiếng.

                    00:00:14.000 --> 00:00:22.000
                    Bạn có thể chuyển đổi Server dự phòng, bật chế độ rạp chiếu hoặc lưu tiến độ xem tiếp tự động.

                    00:00:23.000 --> 00:00:35.000
                    Chúc bạn có những phút giây điện ảnh trọn vẹn cùng Phim Bụi!
                    """;
            String enVtt = """
                    WEBVTT

                    00:00:01.000 --> 00:00:06.000
                    Welcome to Phim Bụi — Crystal-clear ad-free cinema streaming.

                    00:00:06.500 --> 00:00:13.000
                    Enjoy smooth 4K HLS playback with Vietsub, Voice-over, and Dubbed tracks.

                    00:00:14.000 --> 00:00:22.000
                    Switch backup servers seamlessly while preserving your exact playback timestamp.
                    """;
            Files.writeString(subDir.resolve("demo-vi.vtt"), viVtt, StandardCharsets.UTF_8);
            Files.writeString(subDir.resolve("demo-en.vtt"), enVtt, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("Could not write demo VTT subtitles: {}", e.getMessage());
        }
    }

    private void seedSystemSettings() {
        Map<String, String[]> defaults = new LinkedHashMap<>();
        defaults.put("max_watchlists_per_customer", new String[]{"20", "Maximum custom watchlists per Customer (BR-CE-03)"});
        defaults.put("comment_max_length", new String[]{"1000", "Maximum comment length (BR-CR-02)"});
        defaults.put("comment_rate_limit_count", new String[]{"5", "Max comments per window (BR-CR-02)"});
        defaults.put("comment_rate_limit_window_sec", new String[]{"60", "Comment rate limit window in seconds"});
        defaults.put("default_page_size", new String[]{"20", "Default film cards per catalog page (cursor pagination)"});
        defaults.put("homepage_carousel_item_limit", new String[]{"12", "Max items per homepage carousel"});
        defaults.put("default_streaming_server_priority", new String[]{"1", "Default failover priority order"});
        defaults.put("homepage_cache_ttl_sec", new String[]{"300", "Redis TTL for homepage cache"});
        defaults.put("watch_history_sync_interval_sec", new String[]{"15", "Debounced heartbeat interval"});
        defaults.put("max_subtitle_file_size_mb", new String[]{"5", "Max upload MB for .vtt/.srt"});
        defaults.put("max_avatar_file_size_mb", new String[]{"5", "Max upload MB for avatars"});
        defaults.put("login_brute_force_max_failures", new String[]{"5", "Max failed login attempts (BR-AA-09)"});
        defaults.put("login_brute_force_lockout_sec", new String[]{"900", "Temporary lockout duration in seconds"});
        defaults.put("rate_limit_public_rpm", new String[]{"240", "Public catalog requests per minute"});
        defaults.put("rate_limit_search_autocomplete_rpm", new String[]{"120", "Search/autocomplete requests per minute"});
        defaults.put("rate_limit_auth_register_rph", new String[]{"20", "Registration attempts per hour"});
        defaults.put("rate_limit_issue_report_rph", new String[]{"20", "Issue reports per hour"});
        defaults.put("rate_limit_customer_write_rpm", new String[]{"60", "Customer writes per minute"});
        defaults.put("rate_limit_upload_rph", new String[]{"20", "Avatar uploads per hour"});
        defaults.put("rate_limit_staff_rpm", new String[]{"300", "Staff operational requests per minute"});

        defaults.forEach((key, val) -> {
            if (!settingRepo.existsById(key)) {
                settingRepo.save(SystemSetting.builder()
                        .settingKey(key)
                        .settingValue(val[0])
                        .description(val[1])
                        .build());
            } else if ("default_page_size".equals(key)) {
                settingRepo.findBySettingKey(key).ifPresent(existing -> {
                    if ("24".equals(existing.getSettingValue())) {
                        existing.setSettingValue("20");
                        settingRepo.save(existing);
                    }
                });
            }
        });
    }

    private Genre saveGenre(String name, String slug, String desc, int order) {
        return genreRepo.save(Genre.builder().name(name).slug(slug).description(desc).displayOrder(order).isHidden(false).build());
    }

    private Country saveCountry(String name, String slug, int order) {
        return countryRepo.save(Country.builder().name(name).slug(slug).displayOrder(order).isHidden(false).build());
    }

    private Topic saveTopic(String name, String slug, String desc, int order) {
        return topicRepo.save(Topic.builder().name(name).slug(slug).description(desc).displayOrder(order).isHidden(false).build());
    }

    private void linkCredit(Film f, Person p, CreditRole role, String charName, int order) {
        creditRepo.save(FilmCredit.builder()
                .id(new FilmCreditId(f.getId(), p.getId(), role))
                .film(f).person(p).characterName(charName).billingOrder(order).build());
    }

    private void addMovieSources(Film film, boolean vietsub, boolean thuyetMinh, boolean longTieng, String viSub, String enSub) {
        if (vietsub) {
            sourceRepo.save(StreamingSource.builder().film(film).audioVersion(AudioVersion.VIETSUB)
                    .serverLabel("Server #1 (HLS 4K)").streamUrl(HLS_BIG_BUCK).qualityTier("4K").priorityOrder(1).isActive(true).build());
            sourceRepo.save(StreamingSource.builder().film(film).audioVersion(AudioVersion.VIETSUB)
                    .serverLabel("Server #2 (MP4 Full HD)").streamUrl(MP4_SINTEL).qualityTier("1080p").priorityOrder(2).isActive(true).build());
        }
        if (thuyetMinh) {
            sourceRepo.save(StreamingSource.builder().film(film).audioVersion(AudioVersion.THUYET_MINH)
                    .serverLabel("Server #1 (TM HLS)").streamUrl(HLS_TEARS).qualityTier("1080p").priorityOrder(1).isActive(true).build());
            sourceRepo.save(StreamingSource.builder().film(film).audioVersion(AudioVersion.THUYET_MINH)
                    .serverLabel("Server #2 (TM MP4)").streamUrl(MP4_TEARS).qualityTier("720p").priorityOrder(2).isActive(true).build());
        }
        if (longTieng) {
            sourceRepo.save(StreamingSource.builder().film(film).audioVersion(AudioVersion.LONG_TIENG)
                    .serverLabel("Server #1 (LT MP4)").streamUrl(MP4_BIG_BUCK).qualityTier("1080p").priorityOrder(1).isActive(true).build());
        }
        subtitleRepo.save(Subtitle.builder().film(film).languageLabel("Tiếng Việt").fileUrl(viSub).format("VTT").isDefault(true).build());
        subtitleRepo.save(Subtitle.builder().film(film).languageLabel("English").fileUrl(enSub).format("VTT").isDefault(false).build());
    }

    private Episode addSeriesEpisodes(Film film, int seasonNum, String seasonTitle, int year, int count,
                                      boolean vietsub, boolean thuyetMinh, boolean longTieng, String viSub, String enSub) {
        Season season = seasonRepo.save(Season.builder()
                .film(film).seasonNumber(seasonNum).title(seasonTitle).releaseYear(year).build());
        Episode first = null;
        for (int i = 1; i <= count; i++) {
            Episode ep = episodeRepo.save(Episode.builder()
                    .season(season).episodeNumber(i)
                    .title("Hồi " + i + " — Dấu Ấn Bóng Đêm")
                    .durationMinutes(film.getDurationMinutes() != null ? film.getDurationMinutes() : 45)
                    .airDate(LocalDate.of(year, 1, 1).plusWeeks(i))
                    .status(EpisodeStatus.PUBLISHED).build());
            if (first == null) first = ep;

            if (vietsub) {
                sourceRepo.save(StreamingSource.builder().episode(ep).audioVersion(AudioVersion.VIETSUB)
                        .serverLabel("Server #1 (HLS)").streamUrl(i % 2 == 1 ? HLS_BIG_BUCK : HLS_TEARS)
                        .qualityTier("4K").priorityOrder(1).isActive(true).build());
                sourceRepo.save(StreamingSource.builder().episode(ep).audioVersion(AudioVersion.VIETSUB)
                        .serverLabel("Server #2 (MP4)").streamUrl(i % 2 == 1 ? MP4_SINTEL : MP4_BIG_BUCK)
                        .qualityTier("1080p").priorityOrder(2).isActive(true).build());
            }
            if (thuyetMinh) {
                sourceRepo.save(StreamingSource.builder().episode(ep).audioVersion(AudioVersion.THUYET_MINH)
                        .serverLabel("Server #1 (TM)").streamUrl(MP4_TEARS)
                        .qualityTier("1080p").priorityOrder(1).isActive(true).build());
            }
            if (longTieng) {
                sourceRepo.save(StreamingSource.builder().episode(ep).audioVersion(AudioVersion.LONG_TIENG)
                        .serverLabel("Server #1 (LT)").streamUrl(MP4_BIG_BUCK)
                        .qualityTier("1080p").priorityOrder(1).isActive(true).build());
            }
            subtitleRepo.save(Subtitle.builder().episode(ep).languageLabel("Tiếng Việt").fileUrl(viSub).format("VTT").isDefault(true).build());
            subtitleRepo.save(Subtitle.builder().episode(ep).languageLabel("English").fileUrl(enSub).format("VTT").isDefault(false).build());
        }
        return first;
    }
}
