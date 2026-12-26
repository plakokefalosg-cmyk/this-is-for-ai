<script lang="ts">
    import KittySplash from "./KittySplash.svelte";
    import PlayerDoll from "./PlayerDoll.svelte";
    import {browsePath, exitClient, openScreen} from "../../../integration/rest";

    const defaults = {accent: "#ff9f43", waves: true, splash: true, doll: true};
    let look = $state({...defaults});
    let settings = $state(false);
    let custom = $state(false);
    try {
        look = {...defaults, ...JSON.parse(localStorage.getItem("kitty.menu") ?? "{}")};
    } catch {
        // keep defaults if the saved value is unreadable
    }
    $effect(() => localStorage.setItem("kitty.menu", JSON.stringify(look)));
</script>

<div class="title" style="--accent:{look.accent}">
    <KittySplash waves={look.waves} splash={look.splash}/>
    <img src="img/kitty.png" alt=""/>
    <h1>Kitty Client</h1>
    {#if look.doll}<PlayerDoll/>{/if}
    <nav>
        {#if custom}
            <p>1. Export your model as OBJ (Blockbench: File, Export).<br/>
                2. Name it hat.obj or sword.obj. Put its texture beside it as hat.png or sword.png.<br/>
                3. In game, turn on KittyCustom in the LARP tab.</p>
            <button onclick={() => browsePath("custom")}>Open my custom folder</button>
            <button onclick={() => custom = false}>Back</button>
        {:else if settings}
            <label>Drag my player <input type="checkbox" bind:checked={look.doll}/></label>
            <label>Accent color <input type="color" bind:value={look.accent}/></label>
            <label>Paw prints <input type="checkbox" bind:checked={look.waves}/></label>
            <label>Start splash <input type="checkbox" bind:checked={look.splash}/></label>
            <button onclick={() => openScreen("clickgui")}>Mod Menu</button>
            <button onclick={() => openScreen("proxymanager")}>Proxy Manager</button>
            <button onclick={() => settings = false}>Back</button>
        {:else}
            <button onclick={() => openScreen("singleplayer")}>Singleplayer</button>
            <button onclick={() => openScreen("multiplayer")}>Multiplayer</button>
            <button onclick={() => openScreen("options")}>Minecraft Settings</button>
            <button onclick={() => custom = true}>Custom Hats & Swords</button>
            <button onclick={() => settings = true}>Kitty Settings</button>
            <button onclick={exitClient}>Quit Game</button>
        {/if}
    </nav>
</div>

<style>
  .title { position: fixed; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 14px; background: radial-gradient(circle at 50% 110%, #2a1a0e, #050507 60%); color: #f4eee8; }
  p { max-width: 460px; line-height: 1.7; text-align: center; }
  img { width: 96px; position: relative; }
  h1 { margin: 0 0 18px; font-size: 34px; letter-spacing: 6px; text-transform: uppercase; position: relative; }
  nav { display: flex; flex-direction: column; align-items: center; gap: 6px; position: relative; }
  button { background: none; color: inherit; border: 0; border-bottom: 2px solid transparent; padding: 8px 18px; font-size: 18px; cursor: pointer; transition: border-color .2s, letter-spacing .2s, color .2s; }
  button:hover { color: var(--accent); border-color: var(--accent); letter-spacing: 2px; }
  label { display: flex; justify-content: space-between; gap: 24px; width: 260px; font-size: 17px; }
</style>
