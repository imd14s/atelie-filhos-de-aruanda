import React from "react";
import { act, fireEvent, render, screen } from "../test-utils";
import BlogCarousel from "./BlogCarousel";
import type { BlogPost } from "../services/blog.service";

jest.mock("./blog/BlogCard", () => ({
  BlogCard: ({ post }: { post: { title: string } }) => (
    <div data-testid="blog-card">{post.title}</div>
  ),
}));

const makePosts = (count: number): BlogPost[] =>
  Array.from({ length: count }).map((_value, index) => ({
    id: `post-${index}`,
    title: `Artigo ${index}`,
    slug: `artigo-${index}`,
    content: "<p>Conteúdo do artigo</p>",
    categoryId: "categoria-1",
    active: true,
    createdAt: "2026-11-21T00:00:00Z",
    updatedAt: "2026-11-21T00:00:00Z",
  }));

const setViewportWidth = (container: HTMLElement, width: number): HTMLDivElement => {
  const viewport = container.querySelector(
    '[data-testid="blog-carousel-viewport"]',
  ) as HTMLDivElement;
  Object.defineProperty(viewport, "clientWidth", { configurable: true, value: width });
  act(() => {
    window.dispatchEvent(new Event("resize"));
  });
  return viewport;
};

describe("BlogCarousel — padrão dos demais carrosséis", () => {
  afterEach(() => {
    jest.useRealTimers();
    jest.restoreAllMocks();
  });

  it("B01: esconde as setas no mobile e mostra as bolhas abaixo da trilha", () => {
    render(<BlogCarousel posts={makePosts(6)} categories={[]} />);

    expect(screen.getByLabelText("Ver próximos artigos")).toHaveClass("max-sm:hidden");
    expect(screen.getByLabelText("Ver artigos anteriores")).toHaveClass("max-sm:hidden");
    expect(screen.getByTestId("blog-carousel-viewport")).toHaveClass("touch-pan-y");

    const track = screen.getByTestId("blog-carousel-track");
    const dots = screen.getByTestId("blog-carousel-dots");
    expect(dots).toBeInTheDocument();
    expect(screen.getAllByTestId(/^blog-carousel-dot-/)).toHaveLength(5);
    expect(track.compareDocumentPosition(dots) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it("B02: avança de slide ao arrastar para a esquerda", () => {
    const { container } = render(<BlogCarousel posts={makePosts(6)} categories={[]} />);
    const viewport = setViewportWidth(container, 1200);
    const track = screen.getByTestId("blog-carousel-track");
    const initialTransform = track.style.transform;

    fireEvent.touchStart(viewport, { touches: [{ clientX: 300 }] });
    fireEvent.touchEnd(viewport, { changedTouches: [{ clientX: 100 }] });

    expect(track.style.transform).not.toBe(initialTransform);
  });

  it("B03: a bolha marcadora leva direto ao artigo escolhido", () => {
    const { container } = render(<BlogCarousel posts={makePosts(6)} categories={[]} />);
    setViewportWidth(container, 1200);
    const track = screen.getByTestId("blog-carousel-track");
    const initialTransform = track.style.transform;

    fireEvent.click(screen.getByTestId("blog-carousel-dot-2"));

    expect(track.style.transform).not.toBe(initialTransform);
    expect(screen.getByTestId("blog-carousel-dot-2")).toHaveAttribute("aria-current", "true");
  });

  it("B04: avança automaticamente a cada cinco segundos, como o outdoor", () => {
    jest.useFakeTimers();
    const { container } = render(<BlogCarousel posts={makePosts(6)} categories={[]} />);
    setViewportWidth(container, 1200);
    const track = screen.getByTestId("blog-carousel-track");
    const initialTransform = track.style.transform;

    act(() => {
      jest.advanceTimersByTime(5000);
    });

    expect(track.style.transform).not.toBe(initialTransform);
  });

  it("B05: não avança automaticamente quando a aba está oculta", () => {
    jest.useFakeTimers();
    jest.spyOn(document, "hidden", "get").mockReturnValue(true);
    const { container } = render(<BlogCarousel posts={makePosts(6)} categories={[]} />);
    setViewportWidth(container, 1200);
    const track = screen.getByTestId("blog-carousel-track");
    const initialTransform = track.style.transform;

    act(() => {
      jest.advanceTimersByTime(5000);
    });

    expect(track.style.transform).toBe(initialTransform);
  });

  it("B06: sem rolagem não mostra setas nem bolhas", () => {
    render(<BlogCarousel posts={makePosts(1)} categories={[]} />);

    expect(screen.queryByLabelText("Ver próximos artigos")).toBeNull();
    expect(screen.queryByLabelText("Ver artigos anteriores")).toBeNull();
    expect(screen.queryByTestId("blog-carousel-dots")).toBeNull();
  });
});
