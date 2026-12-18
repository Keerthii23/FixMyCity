import { useEffect,useState,type FormEvent } from "react";
import { Link,Navigate,useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getApiErrorMessage } from "../services/authService";
import { createIssue,getIssueCategories,type IssueCategory } from "../services/issueService";
function ReportIssuePage(){
 const {accessToken,user}=useAuth();const navigate=useNavigate();
 const [categories,setCategories]=useState<IssueCategory[]>([]);const [categoryId,setCategoryId]=useState("");
 const [title,setTitle]=useState("");const [description,setDescription]=useState("");
 const [loadingCategories,setLoadingCategories]=useState(true);const [submitting,setSubmitting]=useState(false);const [error,setError]=useState("");
 useEffect(()=>{let active=true;getIssueCategories().then(items=>{if(active)setCategories(items);})
  .catch(e=>{if(active)setError(getApiErrorMessage(e));}).finally(()=>{if(active)setLoadingCategories(false);});
  return ()=>{active=false;};},[]);
 if(!user||!accessToken)return <Navigate to="/login" replace/>;
 async function handleSubmit(event:FormEvent<HTMLFormElement>){
  event.preventDefault();if(!accessToken)return;setError("");setSubmitting(true);
  try{await createIssue(accessToken,{title:title.trim(),description:description.trim(),categoryId:Number(categoryId)});
   navigate("/dashboard",{state:{notice:"Your civic issue has been submitted."}});
  }catch(e){setError(getApiErrorMessage(e));}finally{setSubmitting(false);}
 }
 return <main className="auth-shell"><section className="auth-card report-card" aria-labelledby="report-title">
  <Link className="brand auth-brand" to="/dashboard">FixMyCity</Link><p className="eyebrow">Make your community better</p>
  <h1 id="report-title" className="auth-title">Report a civic issue</h1>
  <p className="auth-copy">Describe the problem clearly. Your account will be attached to this report automatically.</p>
  <form className="auth-form" onSubmit={handleSubmit}>
   <label htmlFor="issueTitle">Issue title</label><input id="issueTitle" required minLength={5} maxLength={120} value={title} onChange={e=>setTitle(e.target.value)} placeholder="e.g. Broken street light"/>
   <label htmlFor="issueCategory">Category</label><select id="issueCategory" required value={categoryId} disabled={loadingCategories||categories.length===0} onChange={e=>setCategoryId(e.target.value)}>
    <option value="">Select a category</option>{categories.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}
   </select>
   <label htmlFor="issueDescription">Description</label><textarea id="issueDescription" required minLength={10} maxLength={5000} rows={5} value={description} onChange={e=>setDescription(e.target.value)} placeholder="Explain what happened and where the issue is located."/>
   {loadingCategories&&<p className="field-hint">Loading categories…</p>}
   {!loadingCategories&&categories.length===0&&<p className="field-hint">No issue categories are available right now.</p>}
   {error&&<p className="form-error" role="alert">{error}</p>}
   <button className="primary-link auth-submit" type="submit" disabled={submitting||loadingCategories||categories.length===0}>{submitting?"Submitting report…":"Submit issue"}</button>
  </form><p className="auth-switch"><Link to="/dashboard">Back to dashboard</Link></p>
 </section></main>;
}
export default ReportIssuePage;
