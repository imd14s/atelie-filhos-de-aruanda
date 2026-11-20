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
}

/**
 * Indicador de posição em carrosséis e galerias.
 * Substitui contadores textuais "1 / N" por bolhas clicáveis, com a atual
 * destacada e as demais discretas. Não renderiza nada quando há um item só.
 * @param props configuração das bolhas e callback de seleção
 * @returns agrupamento acessível de botões de paginação
 */
const PaginationDots: React.FC<PaginationDotsProps> = ({
  total,
  activeIndex,
  onSelect,
  tone = 'brand',
  label = 'slide',
  testIdPrefix = 'pagination',
  className = '',
}) => {
  if (total <= 1) return null;

  const activeStyle = tone === 'light' ? 'w-5 bg-white' : 'w-5 bg-[var(--azul-profundo)]';
  const idleStyle = tone === 'light' ? 'w-1.5 bg-white/50' : 'w-1.5 bg-[var(--azul-profundo)]/25';
  const focusStyle = tone === 'light'
    ? 'focus-visible:ring-white'
    : 'focus-visible:ring-[var(--dourado-suave)]';

  return (
    <div
      data-testid={`${testIdPrefix}-dots`}
      className={classNames('flex items-center justify-center gap-1.5', className)}
    >
      {Array.from({ length: total }, (_value, index) => {
        const isActive = activeIndex === index;
        return (
          <button
            key={index}
            type="button"
            onClick={() => onSelect(index)}
            aria-label={`Ir para ${label} ${index + 1}`}
            aria-current={isActive ? 'true' : undefined}
            data-testid={`${testIdPrefix}-dot-${index}`}
            className={classNames(
              'h-1.5 rounded-full transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-offset-2',
              focusStyle,
              isActive ? activeStyle : idleStyle,
            )}
          />
        );
      })}
    </div>
  );
};

export default PaginationDots;
