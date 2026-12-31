import { useState } from 'react'
import {
  Alert,
  Box,
  CircularProgress,
  Drawer,
  List,
  ListItemButton,
  ListItemText,
  Pagination,
  Toolbar,
  Typography,
} from '@mui/material'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import api, { errorMessage } from '../api/client'

export default function NotificationPanel({ open, close, userId }) {
  const queryClient = useQueryClient()
  const [page, setPage] = useState(1)
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['notifications', userId, page],
    queryFn: () =>
      api
        .get('/notifications', {
          params: { page: page - 1, size: 20, sort: ['createdAt,desc', 'id,desc'] },
        })
        .then((response) => response.data),
  })
  const markRead = useMutation({
    mutationFn: (id) => api.patch(`/notifications/${id}/read`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications', userId] })
      queryClient.invalidateQueries({ queryKey: ['unread', userId] })
    },
  })

  return (
    <Drawer anchor="right" open={open} onClose={close}>
      {/* Empty space as tall as the top bar, which sits above this panel and would hide the heading. */}
      <Toolbar />
      <Box sx={{ width: { xs: 320, sm: 420 }, p: 3 }}>
        <Typography variant="h5">Notifications</Typography>
        {isLoading && <CircularProgress aria-label="Loading notifications" />}
        {isError && <Alert severity="error">{errorMessage(error)}</Alert>}
        {markRead.isError && <Alert severity="error">{errorMessage(markRead.error)}</Alert>}
        <List>
          {data?.content?.map((notification) => (
            <ListItemButton
              key={notification.id}
              sx={{ opacity: notification.read ? 0.65 : 1 }}
              onClick={() => !notification.read && markRead.mutate(notification.id)}
            >
              <ListItemText
                primary={notification.message}
                secondary={new Date(notification.createdAt).toLocaleString()}
              />
            </ListItemButton>
          ))}
        </List>
        {data?.totalPages > 1 && (
          <Pagination
            aria-label="Notification pages"
            count={data.totalPages}
            page={page}
            onChange={(_, value) => setPage(value)}
          />
        )}
        {!isLoading && !isError && !data?.content?.length && (
          <Typography color="text.secondary" mt={3}>
            No notifications on this page.
          </Typography>
        )}
      </Box>
    </Drawer>
  )
}
