# Task: Padronizar carrossel do blog e adicionar avanço automático

## Objetivo
Fazer o carrossel do blog seguir o mesmo padrão dos carrosséis de produtos e aplicar o avanço
automático do outdoor a destaques, promoções e blog.

## Escopo
- `store/src/components/BlogCarousel.tsx`
- `store/src/components/BlogCarousel.test.tsx`
- `store/src/components/Carousel.tsx`
- `store/src/components/Carousel.test.tsx`
- Documentação: `docs/spec/blog.md`, `store/docs/home-highlights.md`, `store/docs/promotions.md`, `docs/MEMORIA.md`

## Critérios de Aceite
- Setas escondidas no mobile no carrossel do blog.
- Bolhas marcadoras abaixo da trilha no blog.
- Gestos de swipe trocam de slide no blog.
- Destaques, promoções e blog avançam sozinhos a cada 5 segundos.
- Aba oculta e transição em andamento suspendem o avanço.
- Timer de segurança de 550 ms libera o travamento.
- Testes impactados, typecheck e lint verdes.

## Status
Concluído em 2026-11-21 na branch `dev`.
