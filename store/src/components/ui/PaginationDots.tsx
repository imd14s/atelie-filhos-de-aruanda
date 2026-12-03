import React from 'react';
import { classNames } from '../../utils/cn';

interface PaginationDotsProps {
  /** Quantidade total de itens navegáveis (produtos, fotos etc.). */
  total: number;
  /** Índice do item atualmente em destaque, começando em zero. */
  activeIndex: number;
  /** Chamado com o índice escolhido quando a bolha é clicada. */
  onSelect: (index: number) => void;
  /** Tema das bolhas: azul da marca sobre fundo claro ou branco sobre fundo escuro. */
  tone?: 'brand' | 'light';
  /** Substantivo usado no rótulo acessível de cada bolha. */
  label?: string;
  /** Prefixo dos atributos de teste, ex.: "carousel" gera "carousel-dots". */
  testIdPrefix?: string;
  /** Classes adicionais de posicionamento aplicadas ao agrupamento. */
  className?: string;
  /** Quantidade máxima de bolhas visíveis ao mesmo tempo. */
  maxVisible?: number;
}

const DOT_SLOT_PX = 24;
const DOT_GAP_PX = 6;
const DEFAULT_MAX_VISIBLE = 5;

/**
 * Indicador de posição em carrosséis e galerias.
 *
 * Quando há mais itens do que o limite visível, as bolhas ficam em uma trilha
 * deslizante: apenas cinco são exibidas por vez e a bolha ativa permanece no
 * centro enquanto a trilha se move para a esquerda.
 */
const PaginationDots: React.FC<PaginationDotsProps> = ({
  total,
  activeIndex,
  onSelect,
  tone = 'brand',
  label = 'slide',
  testIdPrefix = 'pagination',
  className = '',
  maxVisible = DEFAULT_MAX_VISIBLE,
}) => {
  if (total <= 1) return null;

  const safeActiveIndex = Math.max(0, Math.min(activeIndex, total - 1));
  const visibleCount = Math.min(total, Math.max(1, maxVisible));
  const maxStart = Math.max(0, total - visibleCount);
  const start = total <= visibleCount
    ? 0
    : Math.max(0, Math.min(safeActiveIndex - Math.floor(visibleCount / 2), maxStart));

  const activeStyle = tone === 'light' ? 'w-5 bg-white' : 'w-5 bg-[var(--azul-profundo)]';
  const idleStyle = tone === 'light' ? 'w-1.5 bg-white/50' : 'w-1.5 bg-[var(--azul-profundo)]/25';
  const focusStyle = tone === 'light'
    ? 'focus-visible:ring-white'
    : 'focus-visible:ring-[var(--dourado-suave)]';

  const stride = DOT_SLOT_PX + DOT_GAP_PX;
  const viewportWidth = visibleCount * DOT_SLOT_PX + (visibleCount - 1) * DOT_GAP_PX;
  const trackWidth = total * DOT_SLOT_PX + (total - 1) * DOT_GAP_PX;
  const translateX = start * stride;
  const shouldSlide = total > visibleCount;

  const renderDot = (index: number, isVisible: boolean) => {
    const isActive = safeActiveIndex === index;
    return (
      <div
        key={index}
        className="flex h-6 w-6 shrink-0 items-center justify-center"
        aria-hidden={!isVisible}
      >
        <button
          type="button"
          onClick={() => onSelect(index)}
          tabIndex={isVisible ? 0 : -1}
          aria-label={`Ir para ${label} ${index + 1}`}
          aria-current={isActive ? 'true' : undefined}
          data-testid={isVisible ? `${testIdPrefix}-dot-${index - start}` : undefined}
          className={classNames(
            'h-1.5 rounded-full transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-offset-2',
            focusStyle,
            isActive ? activeStyle : idleStyle,
          )}
        />
      </div>
    );
  };

  if (!shouldSlide) {
    return (
      <div
        data-testid={`${testIdPrefix}-dots`}
        className={classNames('flex items-center justify-center gap-1.5', className)}
      >
        {Array.from({ length: total }, (_value, index) => renderDot(index, true))}
      </div>
    );
  }

  return (
    <div
      data-testid={`${testIdPrefix}-dots`}
      className={classNames('flex items-center justify-center', className)}
    >
      <div
        className="overflow-hidden"
        style={{ width: `${viewportWidth}px` }}
      >
        <div
          className="flex items-center gap-1.5 transition-transform duration-300 ease-out motion-reduce:transition-none"
          style={{
            width: `${trackWidth}px`,
            transform: `translateX(-${translateX}px)`,
          }}
        >
          {Array.from({ length: total }, (_value, index) =>
            renderDot(index, index >= start && index < start + visibleCount),
          )}
        </div>
      </div>
    </div>
  );
};

export default PaginationDots;
