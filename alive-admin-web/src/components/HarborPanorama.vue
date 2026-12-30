<template>
  <div class="harbor" aria-hidden="true">
    <div class="sea night" />
    <div class="sea dawn" />
    <span v-for="i in 34" :key="i" class="glint"
      :style="{
        top: 9 + (i * i * 23) % 59 + '%', left: (i * 37) % 98 + '%',
        animationDelay: -i * .77 + 's', animationDuration: 3 + i % 5 + 's',
      }" />
    <i class="meteor"></i>
  </div>
</template>

<style scoped>
.harbor { position: absolute; pointer-events: none; overflow: hidden; }
.sea { position: absolute; inset: 0; background: center center/cover no-repeat; }
.night { background-image: url('../assets/night-whale.webp'); }
.dawn { background-image: url('../assets/dawn-whale.webp'); opacity: 0; transition: opacity .55s ease; }
html[data-theme=light] .dawn { opacity: 1; }
.glint {
  position: absolute; width: 3px; height: 3px; border-radius: 50%; background: #fff;
  box-shadow: 0 0 7px 2px #a5c2ffb3;
  animation: glimmer 5s ease-in-out infinite;
}
.glint:nth-child(4n)::after { content:''; position:absolute; width: 1px; left:1px; top:-5px; height:13px;
  background: linear-gradient(transparent, white, transparent); }
.meteor {
  position: absolute; left: 29%; top: 25%; width: 100px; height: 1px;
  background: linear-gradient(90deg, white, transparent);
  transform: rotate(-24deg); animation: shooting 11s ease infinite;
}
@keyframes glimmer { 0%,60%,100% {opacity:0} 80% {opacity:.88} }
@keyframes shooting {
  0%, 86% { opacity: 0; transform: rotate(-24deg) translateX(100px); }
  90% { opacity: .85; }
  99%, 100% { opacity: 0; transform: rotate(-24deg) translateX(-150px); }
}
</style>
