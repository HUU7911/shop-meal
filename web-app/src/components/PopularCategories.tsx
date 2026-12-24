import ChevronRightIcon from '@mui/icons-material/ChevronRight';
import ExpandLessIcon from '@mui/icons-material/ExpandLess';
import { Box, Button, ButtonBase, Typography } from '@mui/material';
import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { productApi } from '../api/services';
import { getCategoryIcon } from '../utils/categoryIcons';
import { categoryLabel } from '../utils/format';
import AuthImage from './AuthImage';

const DEFAULT_CATEGORIES = ['CAFE', 'NOODLE', 'RICE', 'MILK_TEA'];
// Số thẻ hiện trước khi bấm "Xem thêm" (một hàng trên màn hình rộng)
const VISIBLE = 8;

export default function PopularCategories() {
	const navigate = useNavigate();
	const [params] = useSearchParams();
	const active = params.get('category') ?? '';
	const [names, setNames] = useState<string[]>(DEFAULT_CATEGORIES);
	const [images, setImages] = useState<Record<string, string>>({});
	const [expanded, setExpanded] = useState(false);

	useEffect(() => {
		let live = true;
		productApi
			.categories()
			.then((list) => live && list.length > 0 && setNames(list.map((c) => c.name)))
			.catch(() => undefined);

		// Danh mục chưa có ảnh riêng: mượn ảnh của một món thuộc danh mục đó
		productApi
			.list(1, 100)
			.then((res) => {
				if (!live) return;
				const map: Record<string, string> = {};
				for (const p of res.data) {
					const image = p.images?.[0];
					if (!image) continue;
					for (const c of p.categories ?? []) map[c.name] ??= image;
				}
				setImages(map);
			})
			.catch(() => undefined);

		return () => {
			live = false;
		};
	}, []);

	const hasMore = names.length > VISIBLE;
	// Đang chọn một danh mục nằm ngoài hàng đầu thì vẫn phải nhìn thấy nó
	const showAll = expanded || names.indexOf(active) >= VISIBLE;
	const shown = showAll ? names : names.slice(0, VISIBLE);

	return (
		<Box component="nav" aria-labelledby="popular-categories" sx={{ mt: 3 }}>
			<Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 2, mb: 1.5 }}>
				<Typography id="popular-categories" component="h2" variant="h5">
					Danh mục món ăn phổ biến
				</Typography>
				{hasMore && (
					<Button
						size="small"
						aria-expanded={showAll}
						endIcon={showAll ? <ExpandLessIcon /> : <ChevronRightIcon />}
						onClick={() => {
							// Thu gọn khi đang chọn danh mục bị ẩn: bỏ chọn luôn
							if (showAll && names.indexOf(active) >= VISIBLE) navigate('/');
							setExpanded(!showAll);
						}}
						sx={{ flexShrink: 0 }}
					>
						{showAll ? 'Thu gọn' : 'Xem thêm'}
					</Button>
				)}
			</Box>

			<Box
				sx={{
					display: 'grid',
					gap: { xs: 1, sm: 1.5 },
					gridTemplateColumns: {
						xs: 'repeat(3, minmax(0, 1fr))',
						sm: 'repeat(4, minmax(0, 1fr))',
						md: 'repeat(8, minmax(0, 1fr))',
					},
				}}
			>
				{shown.map((name) => {
					const Icon = getCategoryIcon(name);
					const selected = active === name;
					const label = categoryLabel(name);
					return (
						<ButtonBase
							key={name}
							aria-pressed={selected}
							onClick={() => navigate(selected ? '/' : `/?category=${encodeURIComponent(name)}`)}
							sx={{
								display: 'flex',
								flexDirection: 'column',
								justifyContent: 'flex-start',
								gap: 1,
								px: 1,
								py: 1.5,
								borderRadius: 2,
								border: 1,
								borderColor: selected ? 'primary.main' : 'divider',
								bgcolor: 'background.paper',
								boxShadow: selected
									? (t) => `0 0 0 1px ${t.palette.primary.main}`
									: '0 2px 8px rgba(20,60,45,.07)',
								'&:hover, &.Mui-focusVisible': { borderColor: 'primary.main' },
							}}
						>
							{images[name] ? (
								<AuthImage
									src={images[name]}
									alt=""
									width={64}
									height={64}
									sx={{ borderRadius: '50%', flexShrink: 0 }}
								/>
							) : (
								<Box sx={{ width: 64, height: 64, display: 'grid', placeItems: 'center', flexShrink: 0 }}>
									<Icon color="primary" sx={{ fontSize: 40 }} />
								</Box>
							)}
							<Typography
								variant="body2"
								fontWeight={selected ? 700 : 600}
								textAlign="center"
								lineHeight={1.3}
								sx={{ overflowWrap: 'anywhere' }}
							>
								{label}
							</Typography>
						</ButtonBase>
					);
				})}
			</Box>
		</Box>
	);
}
