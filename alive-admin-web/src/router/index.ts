import { createRouter, createWebHistory } from 'vue-router'
import { readAdminToken } from '../utils/session'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { guestOnly: true },
    },
    {
      path: '/',
      component: () => import('../layouts/AppLayout.vue'),
      children: [
        {
          path: '',
          redirect: '/dashboard',
        },
        {
          path: 'dashboard',
          name: 'dashboard',
          component: () => import('../views/DashboardView.vue'),
        },
        {
          path: 'events',
          name: 'events',
          component: () => import('../views/EventListView.vue'),
        },
        {
          path: 'events/:eventId([1-9][0-9]*)',
          name: 'event-detail',
          component: () => import('../views/EventDetailView.vue'),
          props: true,
        },
      ],
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
  ],
  scrollBehavior: (_to, _from, saved) => saved ?? { top: 0 },
})

router.beforeEach((to) => {
  const hasToken = Boolean(readAdminToken())

  if (to.meta.guestOnly && hasToken) {
    return { path: '/dashboard' }
  }

  if (!to.meta.guestOnly && !hasToken) {
    return {
      path: '/login',
      query: {
        redirect: to.fullPath,
      },
    }
  }

  return true
})

export default router
