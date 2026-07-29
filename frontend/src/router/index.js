import { createRouter, createWebHistory } from 'vue-router'
import OrderList from '../views/OrderList.vue'
import TicketList from '../views/TicketList.vue'

const routes = [
  { path: '/', redirect: '/orders' },
  { path: '/orders', name: 'orders', component: OrderList },
  { path: '/tickets', name: 'tickets', component: TicketList },
]

export default createRouter({
  history: createWebHistory(),
  routes,
})
