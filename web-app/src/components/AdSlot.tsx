import { Box, Paper, Typography } from '@mui/material';
import { useEffect, useState } from 'react';
import type { Advertisement } from '../api/types';
import AuthImage from './AuthImage';

export default function AdSlot({ ads }: { ads: Advertisement[] }) {
    const [index, setIndex] = useState(0);
    const [paused, setPaused] = useState(false);

    useEffect(() => {
        if (paused || ads.length < 2 || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
        const id = window.setInterval(() => setIndex((i) => i + 1), 6000);
        return () => window.clearInterval(id);
    }, [paused, ads.length]);

    const current = ads[index % ads.length];

    return (
        <Paper
            variant="outlined"
            component="aside"
            aria-label="Quảng cáo"
            onMouseEnter={() => setPaused(true)}
            onMouseLeave={() => setPaused(false)}
            sx={{ position: 'relative', overflow: 'hidden', borderRadius: 2, height: { xs: 180, sm: 220, md: 320 } }}
        >
            <AuthImage key={current.id} src={current.url} alt="Quảng cáo" sx={{ width: '100%', height: '100%', objectFit: 'cover' }} />
            <Typography
                variant="caption"
                sx={{ position: 'absolute', top: 8, left: 8, px: 1, borderRadius: 1, bgcolor: 'rgba(0,0,0,.6)', color: '#fff' }}
            >
                Quảng cáo
            </Typography>
        </Paper>
    );
}
