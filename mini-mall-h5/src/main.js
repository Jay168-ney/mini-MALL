import { createApp } from 'vue'
import { createPinia } from 'pinia'
import {
  Button, Tabbar, TabbarItem, Search, Swipe, SwipeItem, Grid, GridItem,
  NavBar, Form, Field, CellGroup, Cell, Popup, Image, Tag, Card,
  SubmitBar, Checkbox, Stepper, ActionBar, ActionBarButton, ActionBarIcon,
  Tabs, Tab, Sidebar, SidebarItem, Rate, PullRefresh, Empty,
  RadioGroup, Radio, ActionSheet, CountDown, Loading,
  Icon, SwipeCell, Skeleton, Progress, Dialog, Uploader
} from 'vant'
import 'vant/lib/index.css'
import './styles/global.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)
app.use(createPinia())
app.use(router)

const vantComponents = [
  Button, Tabbar, TabbarItem, Search, Swipe, SwipeItem, Grid, GridItem,
  NavBar, Form, Field, CellGroup, Cell, Popup, Image, Tag, Card,
  SubmitBar, Checkbox, Stepper, ActionBar, ActionBarButton, ActionBarIcon,
  Tabs, Tab, Sidebar, SidebarItem, Rate, PullRefresh, Empty,
  RadioGroup, Radio, ActionSheet, CountDown, Loading,
  Icon, SwipeCell, Skeleton, Progress, Dialog, Uploader
]
vantComponents.forEach(c => app.component(c.name, c))
app.mount('#app')
