import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import {
  AppBar,
  Avatar,
  Badge,
  Box,
  Drawer,
  IconButton,
  List,
  ListItemButton,
  ListItemText,
  Toolbar,
  Tooltip,
  Typography,
} from '@mui/material'
import Assignment from '@mui/icons-material/Assignment'
import Dashboard from '@mui/icons-material/Dashboard'
import Logout from '@mui/icons-material/Logout'
import MenuIcon from '@mui/icons-material/Menu'
import Notifications from '@mui/icons-material/Notifications'
import People from '@mui/icons-material/People'
import api from '../api/client'
import { clearSessionAndShowLogin, currentUser, dashboardByRole } from '../auth/session'
import NotificationPanel from './NotificationPanel'

export default function Shell({ children }) {
  const user = currentUser()
  const [notificationsOpen, setNotificationsOpen] = useState(false)
  const [menuOpen, setMenuOpen] = useState(false)
  const { data: unreadCount = 0 } = useQuery({
    queryKey: ['unread', user.id],
    queryFn: () => api.get('/notifications/unread-count').then((response) => response.data),
    refetchInterval: 30000,
  })

  const logout = async () => {
    try {
      await api.post('/auth/logout', { refreshToken: sessionStorage.getItem('refreshToken') })
    } finally {
      clearSessionAndShowLogin()
    }
  }

  const items = [
    ['Dashboard', dashboardByRole[user.role], <Dashboard />],
    ['Tickets', '/tickets', <Assignment />],
  ]

  if (user.role === 'ADMIN') {
    items.push(['Users', '/admin/users', <People />])
  }

  return (
    <Box sx={{ display: 'flex' }}>
      <AppBar position="fixed" sx={{ zIndex: 1300 }}>
        <Toolbar>
          <IconButton
            color="inherit"
            aria-label="Open menu"
            edge="start"
            sx={{ mr: 1, display: { xs: 'inline-flex', md: 'none' } }}
            onClick={() => setMenuOpen(true)}
          >
            <MenuIcon />
          </IconButton>
          <Typography variant="h6" fontWeight={800} sx={{ flexGrow: 1 }}>
            SmartDesk
          </Typography>
          <Tooltip title="Notifications">
            <IconButton color="inherit" onClick={() => setNotificationsOpen(true)}>
              <Badge badgeContent={unreadCount} color="error">
                <Notifications />
              </Badge>
            </IconButton>
          </Tooltip>
          <Avatar sx={{ ml: 2, bgcolor: 'secondary.main' }}>{user.fullName[0]}</Avatar>
          <Box ml={1} display={{ xs: 'none', sm: 'block' }}>
            <Typography variant="body2">{user.fullName}</Typography>
            <Typography variant="caption">{user.role.replace('_', ' ')}</Typography>
          </Box>
          <IconButton color="inherit" onClick={logout}>
            <Logout />
          </IconButton>
        </Toolbar>
      </AppBar>
      <Drawer
        variant="permanent"
        sx={{
          display: { xs: 'none', md: 'block' },
          width: 220,
          '& .MuiDrawer-paper': { width: 220, mt: 8, boxSizing: 'border-box' },
        }}
      >
        <List>
          {items.map(([label, to, icon]) => (
            <ListItemButton key={to} component={Link} to={to}>
              {icon}
              <ListItemText sx={{ ml: 2 }} primary={label} />
            </ListItemButton>
          ))}
        </List>
      </Drawer>
      <Drawer
        variant="temporary"
        open={menuOpen}
        onClose={() => setMenuOpen(false)}
        sx={{
          display: { xs: 'block', md: 'none' },
          '& .MuiDrawer-paper': { width: 220, mt: 8, boxSizing: 'border-box' },
        }}
      >
        <List>
          {items.map(([label, to, icon]) => (
            <ListItemButton key={to} component={Link} to={to} onClick={() => setMenuOpen(false)}>
              {icon}
              <ListItemText sx={{ ml: 2 }} primary={label} />
            </ListItemButton>
          ))}
        </List>
      </Drawer>
      <Box component="main" sx={{ flexGrow: 1, p: { xs: 2, md: 4 }, mt: 8, minWidth: 0 }}>
        {children}
      </Box>
      <NotificationPanel
        open={notificationsOpen}
        close={() => setNotificationsOpen(false)}
        userId={user.id}
      />
    </Box>
  )
}
