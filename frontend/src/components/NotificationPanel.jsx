import {Box, Drawer, List, ListItemButton, ListItemText, Typography} from '@mui/material'
import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query'
import api from '../api/client'

export default function NotificationPanel({open, close, userId}) {
  const queryClient = useQueryClient()
  const {data} = useQuery({
    queryKey: ['notifications', userId],
    queryFn: () => api.get('/notifications').then(response => response.data)
  })
  const markRead = useMutation({
    mutationFn: id => api.patch(`/notifications/${id}/read`),
    onSuccess: () => {
      queryClient.invalidateQueries({queryKey: ['notifications', userId]})
      queryClient.invalidateQueries({queryKey: ['unread', userId]})
    }
  })

  return <Drawer anchor="right" open={open} onClose={close}>
    <Box sx={{width: {xs: 320, sm: 420}, p: 3}}>
      <Typography variant="h5">Notifications</Typography>
      <List>{data?.content?.map(notification =>
        <ListItemButton key={notification.id} sx={{opacity: notification.read ? .65 : 1}}
          onClick={() => !notification.read && markRead.mutate(notification.id)}>
          <ListItemText primary={notification.message} secondary={new Date(notification.createdAt).toLocaleString()}/>
        </ListItemButton>)}
      </List>
      {!data?.content?.length && <Typography color="text.secondary" mt={3}>You’re all caught up.</Typography>}
    </Box>
  </Drawer>
}
