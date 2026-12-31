import { useEffect, useState } from 'react'
import {
  Routes,
  Route,
  Navigate,
  Link,
  useNavigate,
  useParams,
  useSearchParams,
} from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Container,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  FormControl,
  IconButton,
  InputAdornment,
  InputLabel,
  MenuItem,
  Pagination,
  Paper,
  Select,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material'
import { useSingleFlight } from '../api/singleFlight'
import Add from '@mui/icons-material/Add'
import Visibility from '@mui/icons-material/Visibility'
import VisibilityOff from '@mui/icons-material/VisibilityOff'
import api, { errorMessage } from '../api/client'
import {
  clearSessionAndShowLogin,
  currentUser,
  dashboardByRole as dashboard,
  saveSession,
} from '../auth/session'
import GuardComponent from '../components/Guard'
import ShellComponent from '../components/Shell'

const Guard = GuardComponent
const Shell = ShellComponent

// Free hosting puts an unused server to sleep. This wakes it when the page opens, and returns true
// while the server has been silent for more than 5 seconds.
function useServerStarting() {
  const [starting, setStarting] = useState(false)
  useEffect(() => {
    let left = false
    let retry
    const slow = setTimeout(() => setStarting(true), 5000)

    const wake = async () => {
      try {
        await api.get('/health')
      } catch (e) {
        // No answer or a 5xx means it is still starting, so ask again. Any other answer means it is awake.
        if (!(e.response?.status < 500)) {
          if (!left) {
            retry = setTimeout(wake, 5000)
          }

          return
        }
      }

      if (!left) {
        clearTimeout(slow)
        setStarting(false)
      }
    }

    wake()

    return () => {
      left = true
      clearTimeout(slow)
      clearTimeout(retry)
    }
  }, [])
  return starting
}

// One-click logins for a public demo. They appear only when these settings exist at build time.
// The demo password ends up in the public page, so use it for demo accounts only and never for an administrator.
function demoAccounts() {
  const {
    VITE_DEMO_EMPLOYEE_EMAIL: employee,
    VITE_DEMO_AGENT_EMAIL: agent,
    VITE_DEMO_PASSWORD: password,
  } = import.meta.env
  return [
    { label: 'Try as Employee', email: employee, password },
    { label: 'Try as Agent', email: agent, password },
  ].filter((a) => a.email && a.password)
}

function AuthPage({ activate = false }) {
  const serverStarting = useServerStarting()
  const nav = useNavigate()
  const [show, setShow] = useState(false)
  const [error, setError] = useState('')
  const [form, setForm] = useState(
    activate
      ? { employeeId: '', email: '', activationCode: '', password: '', confirmPassword: '' }
      : { email: '', password: '' },
  )
  const mutation = useMutation({
    mutationFn: (details) =>
      api.post(`/auth/${activate ? 'activate' : 'login'}`, details).then((r) => r.data),
    onSuccess: (data) => {
      saveSession(data)
      nav(dashboard[data.user.role])
    },
    onError: (e) => setError(errorMessage(e)),
  })

  const submit = (e) => {
    e.preventDefault()
    setError('')

    if (activate && form.password !== form.confirmPassword) {
      return setError('Passwords do not match')
    }

    mutation.mutate(form)
  }

  const demos = activate ? [] : demoAccounts()
  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', gridTemplateColumns: { md: '1fr 1fr' } }}>
      <Box
        sx={{
          display: { xs: 'none', md: 'flex' },
          p: 8,
          color: 'white',
          background: 'linear-gradient(140deg,#073B66,#185FA5 55%,#00A6A6)',
          flexDirection: 'column',
          justifyContent: 'center',
        }}
      >
        <Typography variant="h2" fontWeight={800}>
          SmartDesk
        </Typography>
        <Typography variant="h5" mt={2}>
          Workplace support, without the runaround.
        </Typography>
        <Typography mt={2} sx={{ opacity: 0.82, maxWidth: 520 }}>
          Raise issues, stay in the loop, and get back to your best work.
        </Typography>
      </Box>
      <Box display="flex" alignItems="center">
        <Container maxWidth="sm">
          <Paper elevation={0} sx={{ p: { xs: 3, sm: 5 } }}>
            <Typography variant="h4">
              {activate ? 'Activate your account' : 'Welcome back'}
            </Typography>
            <Typography color="text.secondary" mb={3}>
              {activate
                ? 'Use the details provided by your administrator.'
                : 'Sign in to your SmartDesk workspace.'}
            </Typography>
            <Box component="form" onSubmit={submit}>
              <Stack spacing={2}>
                {serverStarting && (
                  <Alert severity="info">
                    The server is starting. On free hosting this can take 2 to 3 minutes.
                  </Alert>
                )}
                {error && <Alert severity="error">{error}</Alert>}
                {activate && (
                  <>
                    <TextField
                      label="Employee ID"
                      required
                      value={form.employeeId}
                      onChange={(e) => setForm({ ...form, employeeId: e.target.value })}
                    />
                    <TextField
                      label="One-time activation code"
                      required
                      value={form.activationCode}
                      onChange={(e) => setForm({ ...form, activationCode: e.target.value })}
                    />
                  </>
                )}
                <TextField
                  label="Email address"
                  type="email"
                  required
                  value={form.email}
                  onChange={(e) => setForm({ ...form, email: e.target.value })}
                />
                <TextField
                  label="Password"
                  required
                  type={show ? 'text' : 'password'}
                  value={form.password}
                  onChange={(e) => setForm({ ...form, password: e.target.value })}
                  helperText={
                    activate ? '8+ characters with uppercase, lowercase, number and symbol' : ''
                  }
                  InputProps={{
                    endAdornment: (
                      <InputAdornment position="end">
                        <IconButton onClick={() => setShow(!show)}>
                          {show ? <VisibilityOff /> : <Visibility />}
                        </IconButton>
                      </InputAdornment>
                    ),
                  }}
                />
                {activate && (
                  <TextField
                    label="Confirm password"
                    required
                    type={show ? 'text' : 'password'}
                    value={form.confirmPassword}
                    onChange={(e) => setForm({ ...form, confirmPassword: e.target.value })}
                  />
                )}
                <Button
                  size="large"
                  variant="contained"
                  type="submit"
                  disabled={mutation.isPending}
                >
                  {mutation.isPending ? (
                    <CircularProgress size={24} />
                  ) : activate ? (
                    'Activate account'
                  ) : (
                    'Sign in'
                  )}
                </Button>
                <Button component={Link} to={activate ? '/login' : '/activate'}>
                  {activate ? 'Already activated? Sign in' : 'Activate employee account'}
                </Button>
                {demos.length > 0 && (
                  <>
                    <Divider>Demo</Divider>
                    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}>
                      {demos.map(({ label, email, password }) => (
                        <Button
                          key={label}
                          fullWidth
                          variant="outlined"
                          disabled={mutation.isPending || serverStarting}
                          onClick={() => {
                            setError('')
                            mutation.mutate({ email, password })
                          }}
                        >
                          {label}
                        </Button>
                      ))}
                    </Stack>
                  </>
                )}
              </Stack>
            </Box>
          </Paper>
        </Container>
      </Box>
    </Box>
  )
}

function DashboardPage() {
  const user = currentUser()
  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['tickets', 'dashboard', user.id],
    queryFn: () => api.get('/tickets', { params: { size: 5 } }).then((r) => r.data),
    refetchOnMount: 'always',
    refetchOnWindowFocus: true,
  })
  const {
    data: stats = {},
    isLoading: statsLoading,
    isError: statsError,
    refetch: refetchStats,
  } = useQuery({
    queryKey: ['ticket-stats', user.id],
    queryFn: () => api.get('/tickets/stats').then((r) => r.data),
    refetchOnMount: 'always',
    refetchOnWindowFocus: true,
  })
  const labels = {
    EMPLOYEE: ['Employee overview', null],
    SUPPORT_AGENT: ['Support queue', null],
    ADMIN: ['Administrator overview', null],
  }
  const cards = {
    EMPLOYEE: [
      { label: 'Submitted', statuses: ['OPEN', 'ASSIGNED'] },
      { label: 'Being handled', statuses: ['IN_PROGRESS', 'WAITING_FOR_EMPLOYEE'] },
      { label: 'Resolved', statuses: ['RESOLVED'] },
      { label: 'Closed', statuses: ['CLOSED'] },
    ],
    SUPPORT_AGENT: [
      { label: 'Assigned', statuses: ['ASSIGNED'] },
      { label: 'In progress', statuses: ['IN_PROGRESS'] },
      { label: 'Waiting for employee', statuses: ['WAITING_FOR_EMPLOYEE'] },
      { label: 'Resolved', statuses: ['RESOLVED'] },
    ],
    ADMIN: [
      { label: 'Needs assignment', statuses: ['OPEN'] },
      { label: 'Active work', statuses: ['ASSIGNED', 'IN_PROGRESS'] },
      { label: 'Waiting for employee', statuses: ['WAITING_FOR_EMPLOYEE'] },
      { label: 'Resolved', statuses: ['RESOLVED'] },
    ],
  }[user.role]
  return (
    <Shell>
      <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" mb={3}>
        <Box>
          <Typography variant="h4">{labels[user.role][0]}</Typography>
          {labels[user.role][1] && (
            <Typography color="text.secondary">{labels[user.role][1]}</Typography>
          )}
        </Box>
        {user.role === 'EMPLOYEE' && (
          <Button component={Link} to="/tickets/new" startIcon={<Add />} variant="contained">
            New ticket
          </Button>
        )}
      </Stack>
      {statsLoading ? (
        <CircularProgress />
      ) : statsError ? (
        <Alert
          severity="error"
          action={
            <Button color="inherit" onClick={() => refetchStats()}>
              Retry
            </Button>
          }
        >
          Unable to load ticket totals
        </Alert>
      ) : (
        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: 'repeat(2,1fr)', lg: 'repeat(4,1fr)' },
            gap: 2,
            mb: 4,
          }}
        >
          {cards.map((card) => {
            const count = card.statuses.reduce((total, status) => total + (stats[status] || 0), 0)
            const singleStatus = card.statuses.length === 1 ? card.statuses[0] : null
            return (
              <Card
                key={card.label}
                component={Link}
                to={singleStatus ? `/tickets?status=${singleStatus}` : '/tickets'}
                sx={{
                  textDecoration: 'none',
                  color: 'inherit',
                  cursor: 'pointer',
                  '&:hover': { boxShadow: 4, transform: 'translateY(-2px)' },
                  transition: '150ms',
                }}
              >
                <CardContent>
                  <Typography color="text.secondary">{card.label}</Typography>
                  <Typography variant="h3">{count}</Typography>
                  <Typography variant="caption" color="primary">
                    {singleStatus ? 'View tickets' : 'View all tickets'}
                  </Typography>
                </CardContent>
              </Card>
            )
          })}
        </Box>
      )}
      <Typography variant="h5" mb={2}>
        Recent tickets
      </Typography>
      {isLoading ? (
        <CircularProgress />
      ) : isError ? (
        <Alert
          severity="error"
          action={
            <Button color="inherit" onClick={() => refetch()}>
              Retry
            </Button>
          }
        >
          {errorMessage(error)}
        </Alert>
      ) : (
        <TicketTable tickets={data?.content || []} />
      )}
    </Shell>
  )
}

function TicketTable({ tickets }) {
  const me = currentUser()
  return (
    <TableContainer component={Paper}>
      <Table>
        <TableHead>
          <TableRow>
            <TableCell>Ticket</TableCell>
            <TableCell>Category</TableCell>
            <TableCell>Priority</TableCell>
            <TableCell>Status</TableCell>
            <TableCell>Updated</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {tickets.map((t) => (
            <TableRow
              hover
              key={t.id}
              component={Link}
              to={`/tickets/${t.id}`}
              sx={{ textDecoration: 'none', cursor: 'pointer' }}
            >
              <TableCell>
                <b>{t.ticketNumber}</b>
                {me?.role === 'SUPPORT_AGENT' && t.employee?.id === me.id && (
                  <Chip size="small" variant="outlined" label="Created by you" sx={{ ml: 1 }} />
                )}
                <br />
                {t.title}
              </TableCell>
              <TableCell>{t.category}</TableCell>
              <TableCell>
                <Chip size="small" label={t.priority} />
              </TableCell>
              <TableCell>
                <Chip
                  size="small"
                  color={t.status === 'RESOLVED' ? 'success' : 'primary'}
                  label={t.status.replaceAll('_', ' ')}
                />
              </TableCell>
              <TableCell>{new Date(t.updatedAt).toLocaleDateString()}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  )
}

function TicketsPage() {
  const user = currentUser()
  const [searchParams, setSearchParams] = useSearchParams()
  const [page, setPage] = useState(1)
  const [query, setQuery] = useState('')
  // The address bar is the only place the filter is kept, so the Tickets menu link and the Back button both update it.
  const status = searchParams.get('status') || ''
  const [pageStatus, setPageStatus] = useState(status)

  if (status !== pageStatus) {
    setPageStatus(status)
    setPage(1)
  }

  const changeStatus = (value) => {
    const next = new URLSearchParams(searchParams)

    if (value) {
      next.set('status', value)
    } else {
      next.delete('status')
    }

    setSearchParams(next)
  }

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['tickets', user.id, page, status, query],
    queryFn: () =>
      api
        .get('/tickets', {
          params: { page: page - 1, status: status || undefined, query: query || undefined },
        })
        .then((r) => r.data),
    refetchOnMount: 'always',
    refetchOnWindowFocus: true,
  })
  return (
    <Shell>
      <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" mb={3}>
        <Typography variant="h4">Tickets</Typography>
        {user.role === 'EMPLOYEE' && (
          <Button component={Link} to="/tickets/new" variant="contained" startIcon={<Add />}>
            New ticket
          </Button>
        )}
      </Stack>
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} mb={3}>
        <TextField
          size="small"
          label="Search ticket or title"
          value={query}
          onChange={(e) => {
            setQuery(e.target.value)
            setPage(1)
          }}
        />
        <FormControl size="small" sx={{ minWidth: 180 }}>
          <InputLabel>Status</InputLabel>
          <Select label="Status" value={status} onChange={(e) => changeStatus(e.target.value)}>
            <MenuItem value="">All</MenuItem>
            {['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'WAITING_FOR_EMPLOYEE', 'RESOLVED', 'CLOSED'].map(
              (x) => (
                <MenuItem key={x} value={x}>
                  {x.replaceAll('_', ' ')}
                </MenuItem>
              ),
            )}
          </Select>
        </FormControl>
      </Stack>
      {isLoading ? (
        <CircularProgress />
      ) : isError ? (
        <Alert
          severity="error"
          action={
            <Button color="inherit" onClick={() => refetch()}>
              Retry
            </Button>
          }
        >
          {errorMessage(error)}
        </Alert>
      ) : (
        <>
          <TicketTable tickets={data?.content || []} />
          <Pagination
            sx={{ mt: 3 }}
            count={data?.totalPages || 1}
            page={page}
            onChange={(_, v) => setPage(v)}
          />
        </>
      )}
    </Shell>
  )
}

function NewTicket() {
  const nav = useNavigate()
  const [form, setForm] = useState({
    title: '',
    description: '',
    priority: 'MEDIUM',
    categoryId: '',
  })
  const [error, setError] = useState('')
  const lock = useSingleFlight()
  const { data: categories = [] } = useQuery({
    queryKey: ['categories'],
    queryFn: () => api.get('/categories').then((r) => r.data),
  })
  const create = useMutation({
    mutationFn: () =>
      api.post('/tickets', { ...form, categoryId: Number(form.categoryId) }).then((r) => r.data),
    onSuccess: (t) => nav(`/tickets/${t.id}`),
    onError: (e) => setError(errorMessage(e)),
  })
  return (
    <Shell>
      <Typography variant="h4" mb={3}>
        Raise a support ticket
      </Typography>
      <Paper sx={{ p: 3, maxWidth: 800 }}>
        <Stack
          component="form"
          spacing={2}
          onSubmit={(e) => {
            e.preventDefault()
            lock.run(() => create.mutateAsync().catch(() => {}))
          }}
        >
          {error && <Alert severity="error">{error}</Alert>}
          <TextField
            required
            label="Short title"
            value={form.title}
            onChange={(e) => setForm({ ...form, title: e.target.value })}
          />
          <TextField
            required
            multiline
            minRows={5}
            label="Describe the issue"
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
            <FormControl fullWidth required>
              <InputLabel>Category</InputLabel>
              <Select
                label="Category"
                value={form.categoryId}
                onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
              >
                {categories.map((c) => (
                  <MenuItem key={c.id} value={c.id}>
                    {c.name}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
            <FormControl fullWidth>
              <InputLabel>Priority</InputLabel>
              <Select
                label="Priority"
                value={form.priority}
                onChange={(e) => setForm({ ...form, priority: e.target.value })}
              >
                {['LOW', 'MEDIUM', 'HIGH', 'URGENT'].map((x) => (
                  <MenuItem key={x} value={x}>
                    {x}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
          </Stack>
          <Button type="submit" variant="contained" disabled={create.isPending || lock.busy}>
            Create ticket
          </Button>
        </Stack>
      </Paper>
    </Shell>
  )
}

function TicketDetail() {
  const { id } = useParams()
  const user = currentUser()
  const qc = useQueryClient()
  const [body, setBody] = useState('')
  const [resolution, setResolution] = useState('')
  const [agent, setAgent] = useState('')
  const [error, setError] = useState('')
  const lock = useSingleFlight()
  const {
    data: t,
    isLoading,
    isError,
    error: loadError,
    refetch,
  } = useQuery({
    queryKey: ['ticket', user.id, id],
    queryFn: () => api.get(`/tickets/${id}`).then((r) => r.data),
  })
  const { data: agents = [] } = useQuery({
    queryKey: ['agents'],
    queryFn: () => api.get('/users/agents').then((r) => r.data),
    enabled: user.role === 'ADMIN',
  })
  const action = useMutation({
    mutationFn: ({ path, data }) => api.post(`/tickets/${id}/${path}`, data).then((r) => r.data),
    onSuccess: (_, vars) => {
      if (vars.path === 'comments') {
        setBody('')
      }

      if (vars.path === 'transition' && vars.data.status === 'RESOLVED') {
        setResolution('')
      }

      setError('')
      qc.invalidateQueries({ queryKey: ['ticket'] })
      qc.invalidateQueries({ queryKey: ['tickets'] })
    },
    onError: (e) => setError(errorMessage(e)),
  })
  // Errors are shown by the mutation's onError, so the rejection is swallowed here; the lock is released either way.
  const send = (vars) => lock.run(() => action.mutateAsync(vars).catch(() => {}))

  const upload = (e) => {
    const input = e.target
    const file = input.files[0]

    if (!file) {
      return
    }

    const data = new FormData()
    data.append('file', file)
    lock.run(async () => {
      try {
        await api.post(`/tickets/${id}/attachments`, data)
        setError('')
        qc.invalidateQueries({ queryKey: ['ticket'] })
      } catch (ex) {
        setError(errorMessage(ex))
      } finally {
        input.value = ''
      }
    })
  }

  const download = async (a) => {
    try {
      const r = await api.get(`/attachments/${a.id}`, { responseType: 'blob' })
      const url = URL.createObjectURL(r.data)
      const link = document.createElement('a')
      link.href = url
      link.download = a.originalName
      link.click()
      URL.revokeObjectURL(url)
    } catch (ex) {
      // The request asked for a file, so an error answer arrives as a file too. Read it to get its message.
      if (ex.response?.data instanceof Blob) {
        ex.response.data = await ex.response.data
          .text()
          .then(JSON.parse)
          .catch(() => null)
      }

      setError(errorMessage(ex))
    }
  }

  if (isLoading) {
    return (
      <Shell>
        <CircularProgress />
      </Shell>
    )
  }

  if (isError || !t) {
    return (
      <Shell>
        <Alert
          severity="error"
          action={
            <Button color="inherit" onClick={() => refetch()}>
              Retry
            </Button>
          }
        >
          {loadError ? errorMessage(loadError) : 'Ticket could not be loaded'}
        </Alert>
        <Button component={Link} to="/tickets" sx={{ mt: 2 }}>
          Back to tickets
        </Button>
      </Shell>
    )
  }

  const isOwner = t.employee.id === user.id
  const agentActions =
    t.status === 'ASSIGNED' || (t.status === 'OPEN' && t.assignedAgent?.id === user.id)
      ? ['IN_PROGRESS']
      : t.status === 'IN_PROGRESS'
        ? ['WAITING_FOR_EMPLOYEE', 'RESOLVED']
        : t.status === 'WAITING_FOR_EMPLOYEE'
          ? ['IN_PROGRESS', 'RESOLVED']
          : []
  return (
    <Shell>
      <Stack direction={{ xs: 'column', md: 'row' }} spacing={3}>
        <Box flex={1} minWidth={0}>
          <Stack direction="row" spacing={1} alignItems="center">
            <Typography variant="overline">{t.ticketNumber}</Typography>
            <Chip size="small" label={t.priority} />
            <Chip size="small" color="primary" label={t.status.replaceAll('_', ' ')} />
          </Stack>
          <Typography variant="h4" mb={1}>
            {t.title}
          </Typography>
          <Typography color="text.secondary">
            {t.category} · opened by {t.employee.fullName} ·{' '}
            {new Date(t.createdAt).toLocaleString()}
          </Typography>
          {error && (
            <Alert severity="error" sx={{ mt: 2 }}>
              {error}
            </Alert>
          )}
          <Paper sx={{ p: 3, my: 3 }}>
            <Typography sx={{ whiteSpace: 'pre-wrap' }}>{t.description}</Typography>
          </Paper>
          {t.resolution && (
            <Alert severity="success" sx={{ mb: 3 }}>
              <b>Resolution:</b> {t.resolution}
            </Alert>
          )}
          <Typography variant="h5" mb={2}>
            Conversation
          </Typography>
          <Stack spacing={2}>
            {t.comments.map((c) => (
              <Paper key={c.id} sx={{ p: 2 }}>
                <Stack direction="row" justifyContent="space-between">
                  <b>{c.author.fullName}</b>
                  <Typography variant="caption">
                    {new Date(c.createdAt).toLocaleString()}
                  </Typography>
                </Stack>
                <Typography mt={1} sx={{ whiteSpace: 'pre-wrap' }}>
                  {c.body}
                </Typography>
              </Paper>
            ))}
          </Stack>
          {t.status !== 'CLOSED' && (
            <Stack direction="row" spacing={1} mt={2}>
              <TextField
                fullWidth
                size="small"
                label="Add a comment"
                value={body}
                onChange={(e) => setBody(e.target.value)}
              />
              <Button
                variant="contained"
                disabled={!body.trim() || lock.busy}
                onClick={() => send({ path: 'comments', data: { body } })}
              >
                Send
              </Button>
            </Stack>
          )}
        </Box>
        <Box sx={{ width: { xs: '100%', md: 330 } }}>
          <Paper sx={{ p: 2 }}>
            <Typography variant="h6">Actions</Typography>
            <Divider sx={{ my: 2 }} />
            <Typography variant="body2" color="text.secondary">
              Assigned agent
            </Typography>
            <Typography mb={2}>{t.assignedAgent?.fullName || 'Unassigned'}</Typography>
            {user.role === 'ADMIN' && (
              <Stack spacing={1}>
                {t.assignedAgent?.id === t.employee.id && (
                  <Alert severity="warning">
                    This ticket is assigned to the person who created it. Please reassign it to
                    another agent.
                  </Alert>
                )}
                <FormControl size="small" fullWidth>
                  <InputLabel>Support agent</InputLabel>
                  <Select
                    label="Support agent"
                    value={agent}
                    onChange={(e) => setAgent(e.target.value)}
                  >
                    {agents
                      .filter((a) => a.id !== t.employee.id)
                      .map((a) => (
                        <MenuItem key={a.id} value={a.id}>
                          {a.fullName}
                        </MenuItem>
                      ))}
                  </Select>
                </FormControl>
                <Button
                  variant="contained"
                  disabled={!agent || lock.busy}
                  onClick={() => send({ path: 'assign', data: { agentId: Number(agent) } })}
                >
                  Assign
                </Button>
              </Stack>
            )}
            {user.role === 'SUPPORT_AGENT' && !isOwner && (
              <Stack spacing={1}>
                {agentActions
                  .filter((x) => x !== 'RESOLVED')
                  .map((s) => (
                    <Button
                      key={s}
                      variant="outlined"
                      disabled={lock.busy}
                      onClick={() => send({ path: 'transition', data: { status: s } })}
                    >
                      Move to {s.replaceAll('_', ' ')}
                    </Button>
                  ))}
                {agentActions.includes('RESOLVED') && (
                  <>
                    <TextField
                      multiline
                      minRows={3}
                      label="Final resolution"
                      value={resolution}
                      onChange={(e) => setResolution(e.target.value)}
                    />
                    <Button
                      color="success"
                      variant="contained"
                      disabled={!resolution.trim() || lock.busy}
                      onClick={() =>
                        send({ path: 'transition', data: { status: 'RESOLVED', resolution } })
                      }
                    >
                      Resolve ticket
                    </Button>
                  </>
                )}
              </Stack>
            )}
            {(user.role === 'EMPLOYEE' || isOwner) && t.status === 'RESOLVED' && (
              <Stack spacing={1}>
                <Button
                  color="success"
                  variant="contained"
                  disabled={lock.busy}
                  onClick={() => send({ path: 'transition', data: { status: 'CLOSED' } })}
                >
                  Close ticket
                </Button>
                <Button
                  disabled={lock.busy}
                  onClick={() => send({ path: 'transition', data: { status: 'ASSIGNED' } })}
                >
                  Reopen
                </Button>
              </Stack>
            )}
            <Divider sx={{ my: 2 }} />
            <Typography variant="h6">Attachments</Typography>
            {t.attachments.map((a) => (
              <Button key={a.id} onClick={() => download(a)}>
                {a.originalName}
              </Button>
            ))}
            {t.status !== 'CLOSED' && (
              <Button
                component="label"
                variant="outlined"
                fullWidth
                disabled={lock.busy}
                sx={{ mt: 1 }}
              >
                Upload file
                <input
                  hidden
                  disabled={lock.busy}
                  type="file"
                  accept=".pdf,.png,.jpg,.jpeg,.docx,.txt"
                  onChange={upload}
                />
              </Button>
            )}
            <Divider sx={{ my: 2 }} />
            <Typography variant="h6">History</Typography>
            {t.history.map((h, i) => (
              <Typography key={i} variant="body2" mt={1}>
                {h.from || 'NEW'} → {h.to}
                <br />
                <Typography component="span" variant="caption">
                  {h.changedBy} · {new Date(h.changedAt).toLocaleString()}
                </Typography>
              </Typography>
            ))}
          </Paper>
        </Box>
      </Stack>
    </Shell>
  )
}

function UsersPage() {
  const qc = useQueryClient()
  const nav = useNavigate()
  const current = currentUser()
  const [open, setOpen] = useState(false)
  const [successor, setSuccessor] = useState(null)
  const [credentials, setCredentials] = useState(null)
  const [mode, setMode] = useState('EMPLOYEE')
  const [form, setForm] = useState({
    fullName: '',
    employeeId: '',
    department: '',
    email: '',
    password: '',
  })
  const [error, setError] = useState('')
  const [page, setPage] = useState(1)
  const lock = useSingleFlight()
  const {
    data,
    isLoading,
    isError,
    error: loadError,
  } = useQuery({
    queryKey: ['users', current.id, page],
    queryFn: () =>
      api
        .get('/users', { params: { page: page - 1, size: 20, sort: ['fullName,asc', 'id,asc'] } })
        .then((r) => r.data),
  })
  const { data: transfers = [] } = useQuery({
    queryKey: ['admin-transfers'],
    queryFn: () => api.get('/admin-transfers').then((r) => r.data),
  })
  const create = useMutation({
    mutationFn: () =>
      mode === 'ADMIN'
        ? api.post('/users', { ...form, department: null, role: 'ADMIN' }).then((r) => r.data)
        : api
            .post('/users/provision', {
              fullName: form.fullName,
              email: form.email,
              department: form.department,
              role: mode,
            })
            .then((r) => r.data),
    onSuccess: (data) => {
      setOpen(false)
      setError('')

      if (mode !== 'ADMIN') {
        setCredentials(data)
      }

      qc.invalidateQueries({ queryKey: ['users'] })
    },
    onError: (e) => setError(errorMessage(e)),
  })
  const regenerate = useMutation({
    mutationFn: (id) => api.post(`/users/${id}/activation-code`).then((r) => r.data),
    onSuccess: setCredentials,
    onError: (e) => setError(errorMessage(e)),
  })
  const promote = useMutation({
    mutationFn: (id) => api.patch(`/users/${id}/promote`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['users'] }),
    onError: (e) => setError(errorMessage(e)),
  })
  const toggle = useMutation({
    mutationFn: (u) => api.patch(`/users/${u.id}/active`, { active: !u.active }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['users'] }),
    onError: (e) => setError(errorMessage(e)),
  })
  const transfer = useMutation({
    mutationFn: () => api.post('/admin-transfers', { successorAdministratorId: successor.id }),
    onSuccess: () => clearSessionAndShowLogin(),
    onError: (e) => {
      setError(errorMessage(e))
      setSuccessor(null)
    },
  })
  // Errors are shown by each mutation's onError; the lock is released either way.
  const send = (mutation, value) => lock.run(() => mutation.mutateAsync(value).catch(() => {}))
  const status = (u) =>
    u.role === 'ADMIN'
      ? u.administratorState === 'ACTIVE'
        ? ['Active', 'success']
        : u.administratorState === 'PENDING'
          ? ['Pending handover', 'warning']
          : ['Former administrator', 'default']
      : u.accountState === 'PENDING_ACTIVATION'
        ? ['Pending activation', 'warning']
        : u.accountState === 'ACTIVE'
          ? ['Active', 'success']
          : ['Disabled', 'default']

  const beginCreate = (role) => {
    setMode(role)
    setForm({ fullName: '', employeeId: '', department: '', email: '', password: '' })
    setError('')
    setOpen(true)
  }

  return (
    <Shell>
      <Stack
        direction={{ xs: 'column', md: 'row' }}
        spacing={1}
        justifyContent="space-between"
        mb={3}
      >
        <Typography variant="h4">User management</Typography>
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}>
          <Button variant="contained" startIcon={<Add />} onClick={() => beginCreate('EMPLOYEE')}>
            Create employee
          </Button>
          <Button variant="outlined" onClick={() => beginCreate('SUPPORT_AGENT')}>
            Create support agent
          </Button>
          <Button variant="outlined" onClick={() => beginCreate('ADMIN')}>
            Create administrator
          </Button>
        </Stack>
      </Stack>
      {error && (
        <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError('')}>
          {error}
        </Alert>
      )}
      <TableContainer component={Paper}>
        <Table>
          <TableHead>
            <TableRow>
              <TableCell>Name</TableCell>
              <TableCell>Employee ID</TableCell>
              <TableCell>Department</TableCell>
              <TableCell>Role</TableCell>
              <TableCell>Status</TableCell>
              <TableCell />
            </TableRow>
          </TableHead>
          <TableBody>
            {data?.content?.map((u) => {
              const [label, color] = status(u)
              return (
                <TableRow key={u.id}>
                  <TableCell>
                    {u.fullName}
                    <br />
                    <Typography variant="caption">{u.email}</Typography>
                  </TableCell>
                  <TableCell>{u.employeeId}</TableCell>
                  <TableCell>{u.role === 'ADMIN' ? 'Not applicable' : u.department}</TableCell>
                  <TableCell>{u.role.replace('_', ' ')}</TableCell>
                  <TableCell>
                    <Chip size="small" color={color} label={label} />
                  </TableCell>
                  <TableCell>
                    {u.role === 'ADMIN' ? (
                      u.administratorState === 'PENDING' ? (
                        <Button color="warning" onClick={() => setSuccessor(u)}>
                          Transfer control
                        </Button>
                      ) : u.id === current.id ? (
                        <Typography variant="caption">Current administrator</Typography>
                      ) : null
                    ) : (
                      <Stack direction="row">
                        {u.accountState === 'PENDING_ACTIVATION' ? (
                          <Button disabled={lock.busy} onClick={() => send(regenerate, u.id)}>
                            New code
                          </Button>
                        ) : (
                          <Button disabled={lock.busy} onClick={() => send(toggle, u)}>
                            {u.active ? 'Disable' : 'Activate'}
                          </Button>
                        )}
                        {u.role === 'EMPLOYEE' && u.accountState === 'ACTIVE' && (
                          <Button
                            color="secondary"
                            disabled={lock.busy}
                            onClick={() =>
                              window.confirm(`Promote ${u.fullName} to support agent?`) &&
                              send(promote, u.id)
                            }
                          >
                            Promote
                          </Button>
                        )}
                      </Stack>
                    )}
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </TableContainer>
      {isLoading && <CircularProgress aria-label="Loading users" />}
      {isError && <Alert severity="error">{errorMessage(loadError)}</Alert>}
      {data?.totalPages > 1 && (
        <Pagination
          aria-label="User pages"
          sx={{ mt: 3 }}
          count={data.totalPages}
          page={page}
          onChange={(_, value) => setPage(value)}
        />
      )}
      <Typography variant="h5" mt={4} mb={2}>
        Administrator handover history
      </Typography>
      <TableContainer component={Paper}>
        <Table>
          <TableHead>
            <TableRow>
              <TableCell>Previous administrator</TableCell>
              <TableCell>New administrator</TableCell>
              <TableCell>Status</TableCell>
              <TableCell>Transferred</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {transfers.map((t) => (
              <TableRow key={t.id}>
                <TableCell>
                  {t.previousAdministrator.fullName}
                  <br />
                  <Typography variant="caption">{t.previousAdministrator.employeeId}</Typography>
                </TableCell>
                <TableCell>
                  {t.newAdministrator.fullName}
                  <br />
                  <Typography variant="caption">{t.newAdministrator.employeeId}</Typography>
                </TableCell>
                <TableCell>
                  <Chip size="small" color="success" label={t.status} />
                </TableCell>
                <TableCell>{new Date(t.transferredAt).toLocaleString()}</TableCell>
              </TableRow>
            ))}
            {!transfers.length && (
              <TableRow>
                <TableCell colSpan={4}>
                  <Typography color="text.secondary">
                    No administrator handovers have been completed.
                  </Typography>
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </TableContainer>
      <Dialog open={open} onClose={() => setOpen(false)} fullWidth>
        <DialogTitle>Create {mode.replace('_', ' ').toLowerCase()}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} mt={1}>
            {error && <Alert severity="error">{error}</Alert>}
            <TextField
              required
              label="Full name"
              value={form.fullName}
              onChange={(e) => setForm({ ...form, fullName: e.target.value })}
            />
            {mode === 'ADMIN' && (
              <TextField
                required
                label="Administrator ID"
                value={form.employeeId}
                onChange={(e) => setForm({ ...form, employeeId: e.target.value })}
              />
            )}
            {mode !== 'ADMIN' && (
              <TextField
                required
                label="Department"
                value={form.department}
                onChange={(e) => setForm({ ...form, department: e.target.value })}
              />
            )}
            <TextField
              required
              label="Email"
              type="email"
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
            />
            {mode === 'ADMIN' && (
              <TextField
                required
                label="Password"
                type="password"
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
              />
            )}
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setOpen(false)}>Cancel</Button>
          <Button variant="contained" disabled={lock.busy} onClick={() => send(create)}>
            Create
          </Button>
        </DialogActions>
      </Dialog>
      <Dialog
        open={Boolean(successor)}
        onClose={() => !transfer.isPending && setSuccessor(null)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>Transfer administrator control?</DialogTitle>
        <DialogContent>
          <Alert severity="warning" sx={{ mb: 2 }}>
            This action immediately ends your administrator access and signs you out.
          </Alert>
          <Typography>
            Control will transfer from <b>{current.fullName}</b> to <b>{successor?.fullName}</b>.
            All tickets and audit history will remain unchanged.
          </Typography>
        </DialogContent>
        <DialogActions>
          <Button disabled={transfer.isPending} onClick={() => setSuccessor(null)}>
            Cancel
          </Button>
          <Button
            color="warning"
            variant="contained"
            disabled={transfer.isPending || lock.busy}
            onClick={() => send(transfer)}
          >
            {transfer.isPending ? 'Transferring…' : 'Confirm transfer'}
          </Button>
        </DialogActions>
      </Dialog>
      <Dialog
        open={Boolean(credentials)}
        onClose={() => setCredentials(null)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>Account created successfully</DialogTitle>
        <DialogContent>
          <Alert severity="warning" sx={{ mb: 2 }}>
            Copy these details now. The activation code will not be shown again.
          </Alert>
          <Stack spacing={1}>
            <Typography>
              <b>Employee ID:</b> {credentials?.user.employeeId}
            </Typography>
            <Typography>
              <b>Activation code:</b> {credentials?.activationCode}
            </Typography>
            <Typography>
              <b>Expires:</b>{' '}
              {credentials && new Date(credentials.activationCodeExpiresAt).toLocaleString()}
            </Typography>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button
            onClick={() =>
              navigator.clipboard.writeText(
                `Employee ID: ${credentials.user.employeeId}\nActivation code: ${credentials.activationCode}`,
              )
            }
          >
            Copy details
          </Button>
          <Button variant="contained" onClick={() => setCredentials(null)}>
            Done
          </Button>
        </DialogActions>
      </Dialog>
    </Shell>
  )
}

export default function App() {
  const user = currentUser()
  return (
    <Routes>
      <Route path="/" element={<Navigate to={user ? dashboard[user.role] : '/login'} replace />} />
      <Route path="/login" element={user ? <Navigate to={dashboard[user.role]} /> : <AuthPage />} />
      <Route
        path="/activate"
        element={user ? <Navigate to={dashboard[user.role]} /> : <AuthPage activate />}
      />
      <Route path="/register" element={<Navigate to="/activate" replace />} />
      <Route
        path="/employee/dashboard"
        element={
          <Guard roles={['EMPLOYEE']}>
            <DashboardPage />
          </Guard>
        }
      />
      <Route
        path="/agent/dashboard"
        element={
          <Guard roles={['SUPPORT_AGENT']}>
            <DashboardPage />
          </Guard>
        }
      />
      <Route
        path="/admin/dashboard"
        element={
          <Guard roles={['ADMIN']}>
            <DashboardPage />
          </Guard>
        }
      />
      <Route
        path="/tickets"
        element={
          <Guard roles={['EMPLOYEE', 'SUPPORT_AGENT', 'ADMIN']}>
            <TicketsPage />
          </Guard>
        }
      />
      <Route
        path="/tickets/new"
        element={
          <Guard roles={['EMPLOYEE']}>
            <NewTicket />
          </Guard>
        }
      />
      <Route
        path="/tickets/:id"
        element={
          <Guard roles={['EMPLOYEE', 'SUPPORT_AGENT', 'ADMIN']}>
            <TicketDetail />
          </Guard>
        }
      />
      <Route
        path="/admin/users"
        element={
          <Guard roles={['ADMIN']}>
            <UsersPage />
          </Guard>
        }
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
