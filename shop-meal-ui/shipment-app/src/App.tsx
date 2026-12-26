import  {Route, Routes} from "react-router-dom";
import {lazy} from "react";

const HomePage = lazy(() => import("./pages/HomePage"));

export default function App() {
  return (
    <Routes>
        <Route path="/" element={<HomePage />} />
    </Routes>
  )
}