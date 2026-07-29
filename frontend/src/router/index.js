import { createRouter, createWebHistory } from 'vue-router'
import OrderList from '../views/OrderList.vue'
import TicketList from '../views/TicketList.vue'
import Login from '../views/Login.vue'
import PlaceholderPage from '../views/PlaceholderPage.vue'
import { isLoggedIn } from '../api/auth'

const routes = [
  { path: '/login', name: 'login', component: Login, meta: { public: true } },
  { path: '/', redirect: '/orders' },
  { path: '/orders', name: 'orders', component: OrderList },
  { path: '/tickets', name: 'tickets', component: TicketList },
  {
    path: '/logistics',
    name: 'logistics',
    component: PlaceholderPage,
    props: { title: '物流' },
  },
  {
    path: '/finance',
    name: 'finance',
    component: PlaceholderPage,
    props: { title: '财务' },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  if (to.meta.public) {
    if (isLoggedIn() && to.path === '/login') {
      return '/orders'
    }
    return true
  }
  if (!isLoggedIn()) {
    return '/login'
  }
  return true
})

export default router
