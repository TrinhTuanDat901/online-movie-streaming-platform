import React from 'react';
import { Link } from 'react-router-dom';

interface BrandLogoProps {
  variant?: 'full' | 'compact' | 'icon-only';
  size?: 'sm' | 'md' | 'lg';
  to?: string;
  className?: string;
  isHeader?: boolean;
}

export const BrandLogo: React.FC<BrandLogoProps> = ({
  variant = 'full',
  size = 'md',
  to = '/phimhay',
  className = '',
  isHeader = false,
}) => {
  const sizeClass = `pb-brand--${size}`;
  const headerClass = isHeader ? 'pb-brand--header' : '';
  const uid = React.useId().replace(/:/g, '');
  const beamGradId = `pb-beam-${uid}`;
  const glowGradId = `pb-glow-${uid}`;
  const glassGradId = `pb-glass-${uid}`;

  // Staggered stepped 4-blade pinwheel blade (top-right quadrant, rotated 0/90/180/270)
  const bladePath = 'M 50 4 A 30 46 0 0 1 80 50 L 65 50 A 15 30 0 0 0 50 20 Z';

  return (
    <Link
      to={to}
      className={`pb-brand ${sizeClass} ${headerClass} ${className}`}
      aria-label="Phim Bụi - Phim nét không bụi"
    >
      {/* 1. Left Staggered 4-Blade Golden Pinwheel Icon + Centered White Play Triangle */}
      <svg
        className="pb-brand__icon"
        viewBox="0 0 100 100"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
      >
        <path d={bladePath} fill="#F5C542" />
        <path d={bladePath} fill="#F5C542" transform="rotate(90 50 50)" />
        <path d={bladePath} fill="#F5C542" transform="rotate(180 50 50)" />
        <path d={bladePath} fill="#F5C542" transform="rotate(270 50 50)" />
        <path
          d="M42.5 41.6 C42.5 39.7 44.6 38.6 46.2 39.6 L58.8 47.9 C60.3 48.9 60.3 51.1 58.8 52.1 L46.2 60.4 C44.6 61.4 42.5 60.3 42.5 58.4 Z"
          fill="#FFFFFF"
        />
      </svg>

      {/* 2. Right Wordmark: "Ph" + Tall Vintage Streetlamp "i" + Warm Light Cone + "m Bụi" + Tagline */}
      {variant !== 'icon-only' && (
        <span className="pb-brand__text-group">
          <span className="pb-brand__wordmark">
            <span className="relative z-[2]">Ph</span>
            <span className="pb-brand__lamp" aria-label="i">
              {/* Warm radial lantern glow + diagonal golden spotlight beam */}
              <svg
                className="pb-brand__beam"
                viewBox="0 0 220 120"
                fill="none"
                preserveAspectRatio="none"
                aria-hidden="true"
              >
                <defs>
                  <radialGradient id={glowGradId} cx="50%" cy="50%" r="50%">
                    <stop offset="0%" stopColor="#FFE68A" stopOpacity="0.85" />
                    <stop offset="45%" stopColor="#F5C542" stopOpacity="0.35" />
                    <stop offset="100%" stopColor="#F5C542" stopOpacity="0" />
                  </radialGradient>
                  <linearGradient id={beamGradId} x1="22%" y1="18%" x2="72%" y2="96%">
                    <stop offset="0%" stopColor="#F5C542" stopOpacity="0.58" />
                    <stop offset="58%" stopColor="#F5C542" stopOpacity="0.22" />
                    <stop offset="100%" stopColor="#F5C542" stopOpacity="0" />
                  </linearGradient>
                </defs>
                <circle cx="48" cy="28" r="28" fill={`url(#${glowGradId})`} />
                <polygon points="41,24 56,24 214,116 14,116" fill={`url(#${beamGradId})`} />
              </svg>

              {/* Vintage White Streetlamp SVG */}
              <svg
                className="pb-brand__lamp-svg"
                viewBox="0 0 32 82"
                fill="none"
                xmlns="http://www.w3.org/2000/svg"
                aria-hidden="true"
              >
                <defs>
                  <radialGradient id={glassGradId} cx="50%" cy="45%" r="55%">
                    <stop offset="0%" stopColor="#FFF7CC" />
                    <stop offset="55%" stopColor="#F5C542" />
                    <stop offset="100%" stopColor="#E0A526" />
                  </radialGradient>
                </defs>
                {/* Finial spire & stepped Victorian lantern roof */}
                <path
                  d="M16 1.5 L17.4 5.5 C19.5 6.8 22.8 9.2 25.5 11.4 L26.5 12.6 H5.5 L6.5 11.4 C9.2 9.2 12.5 6.8 14.6 5.5 Z"
                  fill="#FFFFFF"
                />
                {/* Glowing golden lantern glass */}
                <polygon points="8.6,13.4 23.4,13.4 20.4,28.5 11.6,28.5" fill={`url(#${glassGradId})`} />
                {/* Crisp white outer cage & center mullion bars */}
                <path
                  d="M8.6 13.4 L11.6 28.5 M23.4 13.4 L20.4 28.5 M16 13.4 V28.5 M12.2 13.4 L13.8 28.5 M19.8 13.4 L18.2 28.5"
                  stroke="#FFFFFF"
                  strokeWidth="1.25"
                  strokeLinecap="round"
                />
                {/* Lantern bottom collar */}
                <path d="M10.4 28.5 H21.6 L19.6 31.8 H12.4 Z" fill="#FFFFFF" />
                <rect x="13.4" y="31.8" width="5.2" height="2.4" rx="1" fill="#FFFFFF" />
                {/* Tapered streetlamp post + decorative ring + flared pedestal base */}
                <path
                  d="M14.3 34.2 H17.7 L18.1 58 H13.9 Z"
                  fill="#FFFFFF"
                />
                <rect x="12.9" y="57.4" width="6.2" height="2.2" rx="1.1" fill="#FFFFFF" />
                <path
                  d="M13.7 59.6 H18.3 L19.3 73.5 L21.8 77.6 V79.8 H10.2 V77.6 L12.7 73.5 Z"
                  fill="#FFFFFF"
                />
              </svg>
            </span>
            <span className="relative z-[2]">m Bụi</span>
          </span>
          {variant === 'full' && <span className="pb-brand__tagline">Phim nét không bụi</span>}
        </span>
      )}
    </Link>
  );
};
