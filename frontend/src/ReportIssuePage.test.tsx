import {cleanup,render,screen,waitFor} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import {afterEach,describe,expect,it,vi} from "vitest";
import {MemoryRouter} from "react-router-dom";
import ReportIssuePage from "./pages/ReportIssuePage";
import {createIssue,getIssueCategories} from "./services/issueService";
vi.mock("./context/AuthContext",()=>({useAuth:()=>({accessToken:"test-token",user:{id:7,fullName:"Test Citizen",email:"citizen@example.test",role:"CITIZEN"},authenticate:vi.fn(),signOut:vi.fn()})}));
vi.mock("./services/issueService",()=>({createIssue:vi.fn(),getIssueCategories:vi.fn()}));
vi.mock("./services/authService",()=>({getApiErrorMessage:vi.fn(()=>"Unable to submit the report.")}));
describe("civic issue reporting form",()=>{
 afterEach(()=>{cleanup();vi.clearAllMocks();});
 it("loads categories and submits the issue with the bearer token",async()=>{
  vi.mocked(getIssueCategories).mockResolvedValue([{id:2,name:"Street Lighting",slug:"street-lighting",description:"Street lights"}]);
  vi.mocked(createIssue).mockResolvedValue({id:21,title:"Broken street light",description:"The light is not working near the park.",categoryId:2,categoryName:"Street Lighting",reporterId:7,status:"OPEN",priority:"MEDIUM",createdAt:"2026-12-18T00:00:00Z",updatedAt:"2026-12-18T00:00:00Z"});
  const user=userEvent.setup();render(<MemoryRouter><ReportIssuePage/></MemoryRouter>);
  await user.type(screen.getByLabelText(/issue title/i),"Broken street light");
  await user.selectOptions(await screen.findByLabelText(/category/i),"2");
  await user.type(screen.getByLabelText(/description/i),"The light is not working near the park.");
  await user.click(screen.getByRole("button",{name:/submit issue/i}));
  await waitFor(()=>expect(createIssue).toHaveBeenCalledWith("test-token",{title:"Broken street light",description:"The light is not working near the park.",categoryId:2}));
 });
});
