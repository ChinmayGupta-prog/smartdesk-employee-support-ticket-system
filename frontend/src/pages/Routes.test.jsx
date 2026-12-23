// @vitest-environment jsdom
import React from 'react'
import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest'
import {cleanup, fireEvent, render, screen, waitFor, within} from '@testing-library/react'
import '@testing-library/jest-dom/vitest'
import {MemoryRouter} from 'react-router-dom'
import {QueryClient, QueryClientProvider} from '@tanstack/react-query'
import App from './Routes'
import NotificationPanel from '../components/NotificationPanel'
import api from '../api/client'

vi.mock('../api/client',()=>({default:{get:vi.fn(),patch:vi.fn()},errorMessage:()=> 'Request failed'}))
vi.mock('../components/Shell',()=>({default:({children})=><main>{children}</main>}))

let client
beforeEach(()=>{
  vi.clearAllMocks()
  sessionStorage.setItem('user',JSON.stringify({id:1,role:'ADMIN',fullName:'QA Admin'}))
  client=new QueryClient({defaultOptions:{queries:{retry:false},mutations:{retry:false}}})
})
afterEach(()=>{cleanup();client.clear();sessionStorage.clear()})
function mount(component){
  return render(<QueryClientProvider client={client}>{component}</QueryClientProvider>)
}

describe('pagination and search',()=>{
  it('loads users from later pages and can return to page one',async()=>{
    api.get.mockImplementation((path,config)=>{
      if(path==='/admin-transfers')return Promise.resolve({data:[]})
      const page=config.params.page
      return Promise.resolve({data:{totalPages:2,content:[{id:page+2,fullName:page?'Later user':'First user',
        role:'EMPLOYEE',accountState:'ACTIVE',active:true,email:'qa@example.com',employeeId:'QA',department:'QA'}]}})
    })
    mount(<MemoryRouter initialEntries={['/admin/users']}><App/></MemoryRouter>)
    expect(await screen.findByText('First user')).toBeInTheDocument()
    fireEvent.click(within(screen.getByRole('navigation',{name:'User pages'})).getByRole('button',{name:'Go to next page'}))
    expect(await screen.findByText('Later user')).toBeInTheDocument()
    expect(api.get).toHaveBeenCalledWith('/users',expect.objectContaining({params:expect.objectContaining({page:1})}))
    fireEvent.click(within(screen.getByRole('navigation',{name:'User pages'})).getByRole('button',{name:'Go to previous page'}))
    expect(await screen.findByText('First user')).toBeInTheDocument()
  })

  it('resets ticket search to page one from a later page',async()=>{
    api.get.mockResolvedValue({data:{content:[],totalPages:3}})
    mount(<MemoryRouter initialEntries={['/tickets']}><App/></MemoryRouter>)
    const next=await screen.findByRole('button',{name:'Go to next page'})
    fireEvent.click(next)
    await waitFor(()=>expect(api.get).toHaveBeenCalledWith('/tickets',{params:expect.objectContaining({page:1})}))
    fireEvent.change(screen.getByLabelText('Search ticket or title'),{target:{value:'printer'}})
    await waitFor(()=>expect(api.get).toHaveBeenLastCalledWith('/tickets',{params:expect.objectContaining({page:0,query:'printer'})}))
  })

  it('loads older notifications and marks one read on its page',async()=>{
    let read=false
    api.get.mockImplementation((path,config)=>{
      const page=config.params.page
      return Promise.resolve({data:{totalPages:2,content:[{id:page+10,message:page?'Older notification':'Recent notification',
        read:page?read:false,createdAt:'2026-09-16T00:00:00Z'}]}})
    })
    api.patch.mockImplementation(()=>{read=true;return Promise.resolve({data:{read:true}})})
    mount(<NotificationPanel open close={()=>{}} userId={1}/>)
    expect(await screen.findByText('Recent notification')).toBeInTheDocument()
    fireEvent.click(within(screen.getByRole('navigation',{name:'Notification pages'})).getByRole('button',{name:'Go to next page'}))
    expect(await screen.findByText('Older notification')).toBeInTheDocument()
    fireEvent.click(screen.getByText('Older notification'))
    await waitFor(()=>expect(api.patch).toHaveBeenCalledWith('/notifications/11/read'))
    await waitFor(()=>expect(client.getQueryData(['notifications',1,2]).content[0].read).toBe(true))
    expect(screen.getByText('Older notification')).toBeInTheDocument()
  })

  it('shows notification load errors without a misleading empty state',async()=>{
    api.get.mockRejectedValue(new Error('offline'))
    mount(<NotificationPanel open close={()=>{}} userId={1}/>)
    expect(await screen.findByRole('alert')).toHaveTextContent('Request failed')
    expect(screen.queryByText('No notifications on this page.')).not.toBeInTheDocument()
  })
})

describe('ticket detail errors',()=>{
  it('shows an error message instead of a blank page when the ticket cannot be loaded',async()=>{
    api.get.mockRejectedValue(new Error('not found'))
    mount(<MemoryRouter initialEntries={['/tickets/999']}><App/></MemoryRouter>)
    expect(await screen.findByRole('alert')).toHaveTextContent('Request failed')
    expect(screen.getByRole('link',{name:'Back to tickets'})).toHaveAttribute('href','/tickets')
  })
})
