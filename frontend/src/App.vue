<template>
  <!--
    前端根组件 App.vue：
    只放置一个顶层路由出口 <router-view />，由 src/router/index.js 根据当前浏览器地址
    自动渲染整体骨架组件 MainLayout.vue 及其内部的各业务子页面。
  -->
  <router-view />
</template>
