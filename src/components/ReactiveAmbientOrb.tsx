import React, { useEffect, useRef } from 'react';
import { VoiceSessionState } from '../types';

interface Props {
  sessionState: VoiceSessionState;
  inputAmplitude: number;
  outputAmplitude: number;
  onClick: () => void;
}

export const ReactiveAmbientOrb: React.FC<Props> = ({
  sessionState,
  inputAmplitude,
  outputAmplitude,
  onClick
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const animFrameRef = useRef<number | null>(null);
  const stateRef = useRef({ sessionState, inputAmplitude, outputAmplitude });

  useEffect(() => {
    stateRef.current = { sessionState, inputAmplitude, outputAmplitude };
  }, [sessionState, inputAmplitude, outputAmplitude]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    let rotation = 0;
    let idleStep = 0;

    const render = () => {
      const width = canvas.width;
      const height = canvas.height;
      const cx = width / 2;
      const cy = height / 2;
      const baseRadius = Math.min(width, height) * 0.28;

      ctx.clearRect(0, 0, width, height);

      const { sessionState, inputAmplitude, outputAmplitude } = stateRef.current;

      rotation += 0.03;
      idleStep += 0.04;

      if (sessionState === 'IDLE') {
        const pulse = 1 + Math.sin(idleStep) * 0.05;
        const currentR = baseRadius * pulse;

        // Outer soft glow
        const glowGrad = ctx.createRadialGradient(cx, cy, 0, cx, cy, currentR * 1.8);
        glowGrad.addColorStop(0, 'rgba(157, 0, 255, 0.3)');
        glowGrad.addColorStop(1, 'transparent');
        ctx.fillStyle = glowGrad;
        ctx.beginPath();
        ctx.arc(cx, cy, currentR * 1.8, 0, Math.PI * 2);
        ctx.fill();

        // Orbital ring 1
        ctx.strokeStyle = 'rgba(157, 0, 255, 0.4)';
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.arc(cx, cy, currentR * 1.35, 0, Math.PI * 2);
        ctx.stroke();

        // Orbital ring 2
        ctx.strokeStyle = 'rgba(0, 240, 255, 0.25)';
        ctx.lineWidth = 1.5;
        ctx.beginPath();
        ctx.arc(cx, cy, currentR * 1.55, 0, Math.PI * 2);
        ctx.stroke();

        // Core Orb
        const coreGrad = ctx.createRadialGradient(cx, cy, 0, cx, cy, currentR);
        coreGrad.addColorStop(0, 'rgba(200, 150, 255, 0.9)');
        coreGrad.addColorStop(0.5, '#7B61FF');
        coreGrad.addColorStop(1, '#1A0033');
        ctx.fillStyle = coreGrad;
        ctx.beginPath();
        ctx.arc(cx, cy, currentR, 0, Math.PI * 2);
        ctx.fill();

        // Inner core bright
        const innerGrad = ctx.createRadialGradient(cx, cy, 0, cx, cy, currentR * 0.4);
        innerGrad.addColorStop(0, 'rgba(255, 255, 255, 0.8)');
        innerGrad.addColorStop(1, 'transparent');
        ctx.fillStyle = innerGrad;
        ctx.beginPath();
        ctx.arc(cx, cy, currentR * 0.4, 0, Math.PI * 2);
        ctx.fill();

        // Satellite dot
        const satX = cx + Math.cos(rotation * 0.5) * (currentR * 1.35);
        const satY = cy + Math.sin(rotation * 0.5) * (currentR * 1.35);
        ctx.fillStyle = '#00F0FF';
        ctx.shadowColor = '#00F0FF';
        ctx.shadowBlur = 10;
        ctx.beginPath();
        ctx.arc(satX, satY, 4, 0, Math.PI * 2);
        ctx.fill();
        ctx.shadowBlur = 0;
      } else if (sessionState === 'CONNECTING') {
        const pulse = baseRadius * (1 + Math.sin(rotation * 4) * 0.06);

        // Fast rotating arcs
        ctx.strokeStyle = '#FFB800';
        ctx.lineWidth = 3.5;
        ctx.shadowColor = '#FFB800';
        ctx.shadowBlur = 15;
        for (let i = 0; i < 4; i++) {
          const start = rotation * 3 + (i * Math.PI) / 2;
          ctx.beginPath();
          ctx.arc(cx, cy, pulse * 1.4, start, start + Math.PI / 3);
          ctx.stroke();
        }

        ctx.strokeStyle = '#00F0FF';
        ctx.lineWidth = 2.5;
        ctx.shadowColor = '#00F0FF';
        for (let i = 0; i < 3; i++) {
          const start = -rotation * 4 + (i * (2 * Math.PI)) / 3;
          ctx.beginPath();
          ctx.arc(cx, cy, pulse * 1.15, start, start + Math.PI / 2.5);
          ctx.stroke();
        }

        const grad = ctx.createRadialGradient(cx, cy, 0, cx, cy, pulse);
        grad.addColorStop(0, '#FFFFFF');
        grad.addColorStop(0.6, '#FFB800');
        grad.addColorStop(1, '#4A3000');
        ctx.fillStyle = grad;
        ctx.beginPath();
        ctx.arc(cx, cy, pulse, 0, Math.PI * 2);
        ctx.fill();
        ctx.shadowBlur = 0;
      } else if (sessionState === 'LISTENING') {
        const amp = inputAmplitude;
        const currentR = baseRadius * (1 + amp * 0.45);

        // Shockwaves
        for (let w = 1; w <= 4; w++) {
          const wr = currentR + w * 20 * (0.3 + amp * 0.8);
          const alpha = (1 - w / 5) * (0.35 + amp * 0.65);
          ctx.strokeStyle = `rgba(0, 240, 255, ${Math.min(1, alpha)})`;
          ctx.lineWidth = 3 * (1 - w * 0.15);
          ctx.shadowColor = '#00F0FF';
          ctx.shadowBlur = 12 * amp;
          ctx.beginPath();
          ctx.arc(cx, cy, wr, 0, Math.PI * 2);
          ctx.stroke();
        }

        // Fluid polygon wave
        ctx.beginPath();
        const points = 32;
        for (let p = 0; p < points; p++) {
          const rad = (p * (2 * Math.PI)) / points;
          const wave =
            Math.sin(rad * 4 + rotation * 2) * (18 * amp) +
            Math.cos(rad * 6 - rotation * 3) * (12 * amp);
          const r = currentR + wave;
          const px = cx + Math.cos(rad) * r;
          const py = cy + Math.sin(rad) * r;
          if (p === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        }
        ctx.closePath();

        const grad = ctx.createRadialGradient(cx, cy, 0, cx, cy, currentR * 1.2);
        grad.addColorStop(0, '#FFFFFF');
        grad.addColorStop(0.5, '#00F0FF');
        grad.addColorStop(1, '#004466');
        ctx.fillStyle = grad;
        ctx.shadowColor = '#00F0FF';
        ctx.shadowBlur = 20;
        ctx.fill();
        ctx.shadowBlur = 0;
      } else if (sessionState === 'SPEAKING') {
        const amp = outputAmplitude;
        const currentR = baseRadius * (1 + amp * 0.6);

        // Outer aura
        const glowGrad = ctx.createRadialGradient(cx, cy, 0, cx, cy, currentR * (2.2 + amp * 0.5));
        glowGrad.addColorStop(0, 'rgba(255, 0, 122, 0.6)');
        glowGrad.addColorStop(0.5, 'rgba(157, 0, 255, 0.3)');
        glowGrad.addColorStop(1, 'transparent');
        ctx.fillStyle = glowGrad;
        ctx.beginPath();
        ctx.arc(cx, cy, currentR * (2.2 + amp * 0.5), 0, Math.PI * 2);
        ctx.fill();

        // Flame aura
        ctx.beginPath();
        const flamePoints = 40;
        for (let p = 0; p < flamePoints; p++) {
          const rad = (p * (2 * Math.PI)) / flamePoints;
          const frequency =
            (Math.sin(rad * 5 + rotation * 3) * 22 + Math.sin(rad * 8 - rotation * 4) * 14) *
            (0.3 + amp * 0.9);
          const r = currentR + frequency;
          const px = cx + Math.cos(rad) * r;
          const py = cy + Math.sin(rad) * r;
          if (p === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        }
        ctx.closePath();

        const grad = ctx.createRadialGradient(cx, cy, 0, cx, cy, currentR * 1.3);
        grad.addColorStop(0, '#FFFFFF');
        grad.addColorStop(0.4, '#FF007A');
        grad.addColorStop(0.8, '#9D00FF');
        grad.addColorStop(1, '#330018');
        ctx.fillStyle = grad;
        ctx.shadowColor = '#FF007A';
        ctx.shadowBlur = 25;
        ctx.fill();

        // Sassy electric ring
        ctx.strokeStyle = `rgba(255, 0, 122, ${Math.min(1, 0.4 + amp * 0.6)})`;
        ctx.lineWidth = 3.5;
        ctx.beginPath();
        ctx.arc(cx, cy, currentR * (1.3 + amp * 0.3), 0, Math.PI * 2);
        ctx.stroke();
        ctx.shadowBlur = 0;
      } else if (sessionState === 'THINKING') {
        const pulse = baseRadius * (1 + Math.sin(rotation * 2) * 0.1);

        const colors = ['#00F0FF', '#FF007A', '#9D00FF'];
        ctx.lineWidth = 4;
        for (let i = 0; i < 3; i++) {
          ctx.strokeStyle = colors[i];
          ctx.shadowColor = colors[i];
          ctx.shadowBlur = 15;
          const start = rotation * 2 + (i * (2 * Math.PI)) / 3;
          ctx.beginPath();
          ctx.arc(cx, cy, pulse * 1.25, start, start + Math.PI / 2.2);
          ctx.stroke();
        }

        const grad = ctx.createRadialGradient(cx, cy, 0, cx, cy, pulse);
        grad.addColorStop(0, '#FFFFFF');
        grad.addColorStop(0.6, '#9D00FF');
        grad.addColorStop(1, '#1A0033');
        ctx.fillStyle = grad;
        ctx.beginPath();
        ctx.arc(cx, cy, pulse, 0, Math.PI * 2);
        ctx.fill();
        ctx.shadowBlur = 0;
      } else {
        // ERROR state
        ctx.strokeStyle = '#FF3366';
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.arc(cx, cy, baseRadius * 1.3, 0, Math.PI * 2);
        ctx.stroke();

        const grad = ctx.createRadialGradient(cx, cy, 0, cx, cy, baseRadius);
        grad.addColorStop(0, '#FFFFFF');
        grad.addColorStop(0.7, '#FF3366');
        grad.addColorStop(1, '#330011');
        ctx.fillStyle = grad;
        ctx.beginPath();
        ctx.arc(cx, cy, baseRadius, 0, Math.PI * 2);
        ctx.fill();
      }

      animFrameRef.current = requestAnimationFrame(render);
    };

    render();

    return () => {
      if (animFrameRef.current !== null) {
        cancelAnimationFrame(animFrameRef.current);
      }
    };
  }, []);

  return (
    <div
      onClick={onClick}
      className="relative cursor-pointer select-none transition-transform active:scale-95 flex items-center justify-center"
      data-testid="central_ambient_orb"
    >
      <canvas
        ref={canvasRef}
        width={340}
        height={340}
        className="w-[280px] h-[280px] sm:w-[320px] sm:h-[320px]"
      />
    </div>
  );
};
