export const loadMusic = () => {
    const defaults = {title: "", url: "", lyrics: "", playing: false, startedAt: 0, color: "#ff8fc7", font: "sans-serif",
        size: 32, x: 50, y: 75, height: 8, speed: 3, glow: 10, opacity: 100, offset: 0,
        show: true, floating: true, rainbow: false, next: true, card: true, italic: false};
    try {
        return {...defaults, ...JSON.parse(localStorage.getItem("kitty.music") ?? "{}")} as typeof defaults;
    } catch {
        return defaults;
    }
};
