import { Navigate } from 'react-router-dom'
import { currentUser, dashboardByRole } from '../auth/session'

export default function Guard({ roles, children }) {
  const user = currentUser()

  if (!user) {
    return <Navigate to="/login" replace />
  }

  return roles.includes(user.role) ? children : <Navigate to={dashboardByRole[user.role]} replace />
}
