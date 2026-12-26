<script lang="ts">
    import {onMount} from "svelte";
    import {getModules, setModuleEnabled, setTyping} from "../../integration/rest";

    const fresh = () => ({start: "0", now: "0", since: Date.now(), price: "0", amount: 64, minutes: 30, until: 0});
    let data = $state(fresh());
    let clock = $state(Date.now());
    let hidden = $state(false);

    try {
        data = {...fresh(), ...JSON.parse(localStorage.getItem("kitty.donut") ?? "{}")};
    } catch {
        // keep defaults if the saved value is unreadable
    }
    $effect(() => localStorage.setItem("kitty.donut", JSON.stringify(data)));

    onMount(() => {
        const timer = setInterval(() => clock = Date.now(), 1000);
        getModules().then(all => hidden = all.some(m => m.name === "NameProtect" && m.enabled));
        return () => {
            clearInterval(timer);
            setTyping(false);
        };
    });

    /** Reads amounts such as 250k, 1.5m or 2b. */
    function money(text: string) {
        const found = /^\s*(-?[\d.]+)\s*([kmb]?)\s*$/i.exec(text.replaceAll(",", ""));
        if (!found) return 0;
        const scale = {"": 1, k: 1e3, m: 1e6, b: 1e9}[found[2].toLowerCase() as "" | "k" | "m" | "b"];
        return (Number(found[1]) || 0) * scale;
    }

    const short = (n: number) => new Intl.NumberFormat("en", {notation: "compact", maximumFractionDigits: 2}).format(n);
    const span = (ms: number) => new Date(Math.max(0, ms)).toISOString().slice(11, 19);

    let profit = $derived(money(data.now) - money(data.start));
    let perHour = $derived(profit / Math.max((clock - data.since) / 3_600_000, 1 / 60));

    async function toggleNames() {
        await setModuleEnabled("NameProtect", !hidden);
        hidden = !hidden;
    }
</script>

<div class="page" onfocusin={(e) => setTyping(e.target instanceof HTMLInputElement)} onfocusout={() => setTyping(false)}>
    <section>
        <h2>Earnings</h2>
        <label>Starting money <input bind:value={data.start}/></label>
        <label>Money now <input bind:value={data.now}/></label>
        <p>Profit {short(profit)}</p>
        <p>{short(perHour)} per hour, over {span(clock - data.since)}</p>
        <button onclick={() => { data.start = data.now; data.since = Date.now(); }}>New session</button>
    </section>
    <section>
        <h2>Sell calculator</h2>
        <label>Price each <input bind:value={data.price}/></label>
        <label>Items <input type="number" min="0" bind:value={data.amount}/></label>
        <p>Total {short(money(data.price) * (data.amount || 0))}</p>
        <p>{((data.amount || 0) / 64).toFixed(1)} stacks, {((data.amount || 0) / 1728).toFixed(2)} shulkers</p>
    </section>
    <section>
        <h2>Farm countdown</h2>
        <label>Minutes <input type="number" min="1" bind:value={data.minutes}/></label>
        <p>{data.until > clock ? span(data.until - clock) : data.until ? "Ready to collect" : "Not started"}</p>
        <button onclick={() => data.until = Date.now() + (data.minutes || 1) * 60_000}>Start</button>
    </section>
    <section>
        <h2>Streamer mode</h2>
        <p>Hides player names with NameProtect.</p>
        <button onclick={toggleNames}>{hidden ? "On" : "Off"}</button>
    </section>
</div>

<style>
  .page { position: fixed; inset: 90px 40px 40px; overflow-y: auto; display: grid; gap: 14px; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); align-content: start; color: #fff; }
  section { background: rgba(34, 24, 30, .95); border-top: 4px solid #ff8fc7; border-radius: 12px; padding: 14px; display: flex; flex-direction: column; gap: 8px; }
  h2, p { margin: 0; }
  label { display: flex; justify-content: space-between; gap: 8px; }
  input { width: 110px; background: #120d10; color: inherit; border: 1px solid #55404c; border-radius: 6px; padding: 4px 8px; }
  button { background: #ff8fc7; color: #2b1b2c; border: 0; border-radius: 6px; padding: 6px; font-weight: 700; cursor: pointer; }
</style>
